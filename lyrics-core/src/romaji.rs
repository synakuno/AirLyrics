//! Romaji for Japanese lyrics that nobody has romanized. Words are split and read with a reduced IPADIC, looking for the
//! cheapest path as MeCab does, and written the way that lyrics usually are: "kimi no koe o", "tsuyogatte ita".

use flate2::read::ZlibDecoder;
use std::io::Read;
use std::sync::{Arc, Mutex};
use std::time::{Duration, Instant};

static DICTIONARY: &[u8] = include_bytes!("../assets/japanese.dic");

const PARTICLE: u8 = 1;
const JOINS: u8 = 2;
/// Contexts of a common noun and of a symbol, for what is not in the dictionary.
const NOUN: u16 = 1285;
const UNKNOWN_COST: i32 = 14_000;
const FOREIGN_COST: i32 = 3_000;

struct Entry {
    left: u16,
    right: u16,
    cost: i16,
    flag: u8,
    reading: (u32, u8),
}

struct Dictionary {
    text: Vec<u8>,
    /// Start of each word in `text` and of its entries, in the order of the bytes.
    words: Vec<(u32, u32)>,
    entries: Vec<Entry>,
    readings: Vec<u8>,
    matrix: Vec<u8>,
    lefts: usize,
}

struct Reader<'a>(&'a [u8]);

impl<'a> Reader<'a> {
    fn take(&mut self, count: usize) -> Option<&'a [u8]> {
        let (head, tail) = self.0.split_at_checked(count)?;
        self.0 = tail;
        Some(head)
    }

    fn number(&mut self) -> Option<usize> {
        Some(u32::from_le_bytes(self.take(4)?.try_into().ok()?) as usize)
    }

    fn column(&mut self) -> Option<&'a [u8]> {
        let size = self.number()?;
        self.take(size)
    }
}

impl Dictionary {
    fn load() -> Option<Self> {
        let mut raw = Vec::new();
        ZlibDecoder::new(DICTIONARY).read_to_end(&mut raw).ok()?;
        let mut reader = Reader(&raw);
        if reader.take(4)? != b"JPR1" {
            return None;
        }
        let count = reader.number()?;
        let sizes = reader.take(4)?;
        let lefts = u16::from_le_bytes([sizes[0], sizes[1]]) as usize;
        let shared = reader.column()?;
        let lengths = reader.column()?;
        let mut letters = Reader(reader.column()?);
        let counts = reader.column()?;
        let contexts = reader.column()?;
        let costs = reader.column()?;
        let marks = reader.column()?;
        let readings = reader.column()?.to_vec();

        let mut text = Vec::new();
        let mut words = Vec::with_capacity(count + 1);
        let mut first = 0;
        let mut previous = 0;
        for index in 0..count {
            let start = text.len();
            text.extend_from_within(previous..previous + shared[index] as usize);
            text.extend_from_slice(letters.take(lengths[index] as usize)?);
            words.push((start as u32, first));
            first += u32::from(counts[index]);
            previous = start;
        }
        words.push((text.len() as u32, first));

        let mut entries = Vec::with_capacity(marks.len());
        let mut at = 0;
        for (index, mark) in marks.iter().enumerate() {
            let context = &contexts[index * 4..index * 4 + 4];
            entries.push(Entry {
                left: u16::from_le_bytes([context[0], context[1]]),
                right: u16::from_le_bytes([context[2], context[3]]),
                cost: i16::from_le_bytes([costs[index * 2], costs[index * 2 + 1]]),
                flag: mark >> 6,
                reading: (at, mark & 0x3f),
            });
            at += u32::from(mark & 0x3f);
        }
        let matrix = reader.0.to_vec();
        Some(Self {
            text,
            words,
            entries,
            readings,
            matrix,
            lefts,
        })
    }

    fn word(&self, index: usize) -> &[u8] {
        &self.text[self.words[index].0 as usize..self.words[index + 1].0 as usize]
    }

    fn entries_of(&self, word: &[u8]) -> &[Entry] {
        let count = self.words.len() - 1;
        let (mut low, mut high) = (0, count);
        while low < high {
            let middle = (low + high) / 2;
            if self.word(middle) < word {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        if low == count || self.word(low) != word {
            return &[];
        }
        &self.entries[self.words[low].1 as usize..self.words[low + 1].1 as usize]
    }

    fn connection(&self, right: u16, left: u16) -> i32 {
        let at = (right as usize + self.lefts * left as usize) * 2;
        self.matrix.get(at..at + 2).map_or(10_000, |cost| {
            i32::from(i16::from_le_bytes([cost[0], cost[1]]))
        })
    }

    fn reading(&self, entry: &Entry, word: &str) -> String {
        let (at, size) = entry.reading;
        if size == 0 {
            return word.chars().map(katakana).collect();
        }
        self.readings[at as usize..at as usize + size as usize]
            .iter()
            .filter_map(|code| char::from_u32(0x30A0 + u32::from(*code)))
            .collect()
    }
}

struct Node {
    end: usize,
    right: u16,
    total: i32,
    previous: usize,
    flag: u8,
    reading: String,
}

fn katakana(letter: char) -> char {
    match letter {
        'ぁ'..='ゖ' => char::from_u32(letter as u32 + 0x60).unwrap_or(letter),
        _ => letter,
    }
}

fn is_kana(letter: char) -> bool {
    matches!(letter, 'ぁ'..='ゖ' | 'ァ'..='ヺ' | 'ー')
}

fn is_kanji(letter: char) -> bool {
    matches!(letter, '\u{3400}'..='\u{9fff}' | '々' | '\u{f900}'..='\u{faff}')
}

/// Letters that are kept as they are, numbers included, in one piece.
fn is_foreign(letter: char) -> bool {
    !is_kana(letter)
        && !is_kanji(letter)
        && (letter.is_alphanumeric() || matches!(letter, '\'' | '’' | '-'))
}

const KEEP_FOR: Duration = Duration::from_secs(60);
const LONGEST_WORD: usize = 16;

/// The words of a stretch without spaces, with what is known of each.
fn split(dictionary: &Dictionary, text: &str) -> Vec<(String, u8)> {
    let starts: Vec<usize> = text
        .char_indices()
        .map(|(at, _)| at)
        .chain([text.len()])
        .collect();
    let letters: Vec<char> = text.chars().collect();
    let mut nodes = vec![Node {
        end: 0,
        right: 0,
        total: 0,
        previous: 0,
        flag: 0,
        reading: String::new(),
    }];
    let mut ending: Vec<Vec<usize>> = vec![Vec::new(); letters.len() + 1];
    ending[0].push(0);
    for start in 0..letters.len() {
        if ending[start].is_empty() {
            continue;
        }
        let mut add = |end: usize, left: u16, right: u16, cost: i32, flag: u8, reading: String| {
            let best = ending[start]
                .iter()
                .map(|&index| {
                    (
                        nodes[index].total + dictionary.connection(nodes[index].right, left),
                        index,
                    )
                })
                .min();
            if let Some((total, previous)) = best {
                nodes.push(Node {
                    end,
                    right,
                    total: total + cost,
                    previous,
                    flag,
                    reading,
                });
                let added = nodes.len() - 1;
                ending[end].push(added);
            }
        };
        if is_foreign(letters[start]) {
            let end = (start..letters.len())
                .find(|&at| !is_foreign(letters[at]))
                .unwrap_or(letters.len());
            add(
                end,
                NOUN,
                NOUN,
                FOREIGN_COST,
                0,
                letters[start..end].iter().collect(),
            );
            continue;
        }
        let mut known = false;
        for end in start + 1..=letters.len().min(start + LONGEST_WORD) {
            let word = &text[starts[start]..starts[end]];
            for entry in dictionary.entries_of(word.as_bytes()) {
                known = true;
                add(
                    end,
                    entry.left,
                    entry.right,
                    i32::from(entry.cost),
                    entry.flag,
                    dictionary.reading(entry, word),
                );
            }
        }
        // Foreign words in katakana are often missing, and they come in one piece.
        let is_katakana = |at: usize| matches!(letters[at], 'ァ'..='ヺ' | 'ー');
        if is_katakana(start) && (start == 0 || !is_katakana(start - 1)) {
            let end = (start..letters.len())
                .find(|&at| !is_katakana(at))
                .unwrap_or(letters.len());
            add(
                end,
                NOUN,
                NOUN,
                UNKNOWN_COST,
                0,
                letters[start..end].iter().collect(),
            );
        }
        if !known {
            add(
                start + 1,
                NOUN,
                NOUN,
                UNKNOWN_COST * 2,
                0,
                katakana(letters[start]).to_string(),
            );
        }
    }
    let last = ending[letters.len()]
        .iter()
        .copied()
        .min_by_key(|&index| nodes[index].total + dictionary.connection(nodes[index].right, 0));
    let mut words = Vec::new();
    let mut at = last.unwrap_or(0);
    while at != 0 {
        words.push((std::mem::take(&mut nodes[at].reading), nodes[at].flag));
        at = nodes[at].previous;
    }
    debug_assert!(last.is_none_or(|index| nodes[index].end == letters.len()));
    words.reverse();
    words
}

fn syllable(pair: &str) -> Option<&'static str> {
    Some(match pair {
        "キャ" => "kya",
        "キュ" => "kyu",
        "キョ" => "kyo",
        "シャ" => "sha",
        "シュ" => "shu",
        "ショ" => "sho",
        "シェ" => "she",
        "チャ" => "cha",
        "チュ" => "chu",
        "チョ" => "cho",
        "チェ" => "che",
        "ニャ" => "nya",
        "ニュ" => "nyu",
        "ニョ" => "nyo",
        "ヒャ" => "hya",
        "ヒュ" => "hyu",
        "ヒョ" => "hyo",
        "ミャ" => "mya",
        "ミュ" => "myu",
        "ミョ" => "myo",
        "リャ" => "rya",
        "リュ" => "ryu",
        "リョ" => "ryo",
        "ギャ" => "gya",
        "ギュ" => "gyu",
        "ギョ" => "gyo",
        "ジャ" => "ja",
        "ジュ" => "ju",
        "ジョ" => "jo",
        "ジェ" => "je",
        "ビャ" => "bya",
        "ビュ" => "byu",
        "ビョ" => "byo",
        "ピャ" => "pya",
        "ピュ" => "pyu",
        "ピョ" => "pyo",
        "ファ" => "fa",
        "フィ" => "fi",
        "フェ" => "fe",
        "フォ" => "fo",
        "ティ" => "ti",
        "ディ" => "di",
        "トゥ" => "tu",
        "ドゥ" => "du",
        "デュ" => "dyu",
        "ウィ" => "wi",
        "ウェ" => "we",
        "ウォ" => "wo",
        "ヴァ" => "va",
        "ヴィ" => "vi",
        "ヴェ" => "ve",
        "ヴォ" => "vo",
        "ツァ" => "tsa",
        "ツェ" => "tse",
        "ア" | "ァ" => "a",
        "イ" | "ィ" | "ヰ" => "i",
        "ウ" | "ゥ" => "u",
        "エ" | "ェ" | "ヱ" => "e",
        "オ" | "ォ" | "ヲ" => "o",
        "カ" | "ヵ" => "ka",
        "キ" => "ki",
        "ク" => "ku",
        "ケ" | "ヶ" => "ke",
        "コ" => "ko",
        "サ" => "sa",
        "シ" => "shi",
        "ス" => "su",
        "セ" => "se",
        "ソ" => "so",
        "タ" => "ta",
        "チ" => "chi",
        "ツ" => "tsu",
        "テ" => "te",
        "ト" => "to",
        "ナ" => "na",
        "ニ" => "ni",
        "ヌ" => "nu",
        "ネ" => "ne",
        "ノ" => "no",
        "ハ" => "ha",
        "ヒ" => "hi",
        "フ" => "fu",
        "ヘ" => "he",
        "ホ" => "ho",
        "マ" => "ma",
        "ミ" => "mi",
        "ム" => "mu",
        "メ" => "me",
        "モ" => "mo",
        "ヤ" | "ャ" => "ya",
        "ユ" | "ュ" => "yu",
        "ヨ" | "ョ" => "yo",
        "ラ" => "ra",
        "リ" => "ri",
        "ル" => "ru",
        "レ" => "re",
        "ロ" => "ro",
        "ワ" | "ヮ" => "wa",
        "ン" => "n",
        "ガ" => "ga",
        "ギ" => "gi",
        "グ" => "gu",
        "ゲ" => "ge",
        "ゴ" => "go",
        "ザ" => "za",
        "ジ" | "ヂ" => "ji",
        "ズ" | "ヅ" => "zu",
        "ゼ" => "ze",
        "ゾ" => "zo",
        "ダ" => "da",
        "デ" => "de",
        "ド" => "do",
        "バ" => "ba",
        "ビ" => "bi",
        "ブ" => "bu",
        "ベ" => "be",
        "ボ" => "bo",
        "パ" => "pa",
        "ピ" => "pi",
        "プ" => "pu",
        "ペ" => "pe",
        "ポ" => "po",
        "ヴ" => "vu",
        _ => return None,
    })
}

fn latin(reading: &str) -> String {
    let letters: Vec<char> = reading.chars().collect();
    let mut result = String::new();
    let mut doubles = false;
    let mut at = 0;
    while at < letters.len() {
        match letters[at] {
            'ッ' => {
                doubles = true;
                at += 1;
                continue;
            }
            'ー' => {
                if let Some(vowel) = result.chars().last().filter(|last| "aiueo".contains(*last)) {
                    result.push(vowel);
                }
                at += 1;
                continue;
            }
            _ => {}
        }
        let pair = letters
            .get(at..at + 2)
            .map(|two| two.iter().collect::<String>());
        let (sound, used) = match pair.as_deref().and_then(syllable) {
            Some(sound) => (sound.to_owned(), 2),
            None => (
                syllable(&letters[at].to_string())
                    .map_or_else(|| letters[at].to_string(), str::to_owned),
                1,
            ),
        };
        if doubles {
            if sound.starts_with("ch") {
                result.push('t');
            } else if let Some(first) = sound
                .chars()
                .next()
                .filter(|c| c.is_ascii_lowercase() && !"aiueon".contains(*c))
            {
                result.push(first);
            }
            doubles = false;
        }
        // "kin'en" and "kinen" are different words.
        if result.ends_with('n')
            && letters.get(at.wrapping_sub(1)) == Some(&'ン')
            && sound.starts_with(['a', 'i', 'u', 'e', 'o', 'y'])
        {
            result.push('\'');
        }
        result.push_str(&sound);
        at += used;
    }
    result
}

fn romanize_line(dictionary: &Dictionary, line: &str) -> String {
    let mut result = String::new();
    let mut rest = String::new();
    let flush = |rest: &mut String, result: &mut String| {
        if rest.is_empty() {
            return;
        }
        let mut words: Vec<(String, bool)> = Vec::new();
        for (reading, flag) in split(dictionary, rest) {
            // "it" + "ta": the small tsu that ends a stem doubles the start of what follows.
            let continues =
                flag == JOINS || words.last().is_some_and(|(word, _)| word.ends_with('ッ'));
            match words.last_mut() {
                Some((word, particle)) if continues && !*particle => word.push_str(&reading),
                _ => words.push((reading, flag == PARTICLE)),
            }
        }
        for (word, _) in words {
            if !result.is_empty() && !result.ends_with([' ', '(', '"', '“', '-', '~']) {
                result.push(' ');
            }
            result.push_str(&latin(&word));
        }
        rest.clear();
    };
    for letter in line.chars() {
        let mark = match letter {
            '、' | '，' => ',',
            '。' | '．' => '.',
            '！' => '!',
            '？' => '?',
            '（' | '「' | '『' | '【' | '〈' | '《' | '“' => {
                if letter == '（' {
                    '('
                } else {
                    '“'
                }
            }
            '）' | '」' | '』' | '】' | '〉' | '》' | '”' => {
                if letter == '）' {
                    ')'
                } else {
                    '”'
                }
            }
            '…' => '…',
            '〜' | '～' => '~',
            '・' | '\u{3000}' => ' ',
            _ if letter == '’'
                || letter == '\''
                || is_kana(letter)
                || is_kanji(letter)
                || letter.is_alphanumeric() =>
            {
                rest.push(letter);
                continue;
            }
            _ => letter,
        };
        flush(&mut rest, &mut result);
        if matches!(mark, '(' | '“') && !result.is_empty() && !result.ends_with(' ') {
            result.push(' ');
        }
        if mark != ' ' || !result.ends_with(' ') {
            result.push(mark);
        }
    }
    flush(&mut rest, &mut result);
    result.trim().to_owned()
}

/// The dictionary takes some 12 MB, so it is only kept while songs are being looked for.
fn shared() -> Option<Arc<Dictionary>> {
    static KEPT: Mutex<Option<(Arc<Dictionary>, Instant)>> = Mutex::new(None);
    let mut kept = KEPT.lock().ok()?;
    if let Some((dictionary, used)) = kept.as_mut() {
        *used = Instant::now();
        return Some(dictionary.clone());
    }
    let dictionary = Arc::new(Dictionary::load()?);
    *kept = Some((dictionary.clone(), Instant::now()));
    std::thread::spawn(|| loop {
        std::thread::sleep(KEEP_FOR);
        let Ok(mut kept) = KEPT.lock() else { return };
        if kept
            .as_ref()
            .is_none_or(|(_, used)| used.elapsed() >= KEEP_FOR)
        {
            *kept = None;
            return;
        }
    });
    Some(dictionary)
}

/// One line of romaji for each line. Those without Japanese come back empty.
pub(crate) fn romanize(lines: &[&str]) -> Vec<String> {
    use unicode_normalization::UnicodeNormalization;
    let is_japanese = |line: &str| {
        line.chars()
            .any(|letter| is_kana(letter) || is_kanji(letter))
    };
    if !lines.iter().any(|line| is_japanese(line)) {
        return vec![String::new(); lines.len()];
    }
    let Some(dictionary) = shared() else {
        return vec![String::new(); lines.len()];
    };
    lines
        .iter()
        .map(|line| {
            if is_japanese(line) {
                romanize_line(&dictionary, &line.nfkc().collect::<String>())
            } else {
                String::new()
            }
        })
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn writes_japanese_as_lyrics_usually_do() {
        let cases = [
            ("君の声を聞いた", "kimi no koe o kiita"),
            ("私は学校へ行っている", "watashi wa gakkou e itte iru"),
            ("二人には戻れない", "futari ni wa modorenai"),
            ("こんにちは、東京！", "konnichiwa, toukyou!"),
            ("ずっと待ってたマッチ", "zutto matteta matchi"),
        ];
        let lines: Vec<&str> = cases.iter().map(|case| case.0).collect();
        let expected: Vec<&str> = cases.iter().map(|case| case.1).collect();
        assert_eq!(romanize(&lines), expected);
    }

    #[test]
    fn keeps_what_is_not_japanese() {
        assert_eq!(romanize(&["only words", "I love 君"]), ["", "I love kimi"]);
        assert_eq!(romanize(&["only words"]), [""]);
        assert_eq!(latin("キンエン"), "kin'en");
    }

    /// Reads lines from a file and writes their romaji, to measure it against lyrics corrected by hand.
    #[test]
    #[ignore = "needs ROMAJI_INPUT and ROMAJI_OUTPUT"]
    fn romanizes_a_file() {
        let text = std::fs::read_to_string(std::env::var("ROMAJI_INPUT").unwrap()).unwrap();
        let started = std::time::Instant::now();
        let result = romanize(&text.lines().collect::<Vec<_>>());
        eprintln!("{} lines in {:?}", result.len(), started.elapsed());
        std::fs::write(std::env::var("ROMAJI_OUTPUT").unwrap(), result.join("\n")).unwrap();
    }
}
