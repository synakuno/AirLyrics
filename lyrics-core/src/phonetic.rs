//! Compares names by how they sound. The same Japanese song goes by "青春コンプレックス", "Seishun Complex" or
//! "seisyun complex" depending on the catalogue, and by its letters alone it would never be found.

use crate::romaji;
use std::collections::HashMap;
use std::sync::Mutex;

const SAME: f64 = 0.95;
const ALIKE: f64 = 0.90;
const MIN_ALIKE: f64 = 0.75;
const SHORTEST_SKELETON: usize = 4;
const MAX_REMEMBERED: usize = 2_000;

#[derive(Clone, Debug, PartialEq)]
struct Sound {
    /// Every sound, with one spelling for each: "syu" and "shu" are the same.
    full: String,
    /// Only the consonants, since Japanese adds vowels to foreign words: "konpurekkusu" is "complex".
    skeleton: String,
}

fn simplify(text: &str) -> String {
    let mut text = text.to_lowercase();
    for (from, to) in [
        ("tch", "c"),
        ("cch", "c"),
        ("sch", "s"),
        ("sh", "s"),
        ("sy", "s"),
        ("ch", "t"),
        ("ty", "t"),
        ("ts", "t"),
        ("zy", "z"),
        ("jy", "z"),
        ("dy", "z"),
        ("j", "z"),
        ("dg", "z"),
        ("th", "s"),
        ("ph", "h"),
        ("f", "h"),
        ("ck", "k"),
        ("qu", "ku"),
        ("q", "k"),
        ("x", "ks"),
        ("ce", "se"),
        ("ci", "si"),
        ("cy", "si"),
        ("c", "k"),
        ("l", "r"),
        ("v", "b"),
    ] {
        text = text.replace(from, to);
    }
    let mut result = String::new();
    for letter in text.chars().filter(|letter| letter.is_alphanumeric()) {
        if !result.ends_with(letter) {
            result.push(letter);
        }
    }
    // Long vowels are written in several ways.
    for (from, to) in [
        ("ou", "o"),
        ("oo", "o"),
        ("uu", "u"),
        ("ei", "e"),
        ("ee", "e"),
    ] {
        result = result.replace(from, to);
    }
    result
}

fn skeleton(full: &str) -> String {
    let mut result = String::new();
    for (letter, next) in full.chars().zip(full.chars().skip(1).chain(['.'])) {
        if "aiueoyhw".contains(letter) {
            continue;
        }
        // "complex" and "konpurekkusu": before a "p" or a "b" they are one sound.
        let letter = if letter == 'm' && "pb".contains(next) {
            'n'
        } else {
            letter
        };
        if !result.ends_with(letter) {
            result.push(letter);
        }
    }
    result
}

fn sound(name: &str) -> Sound {
    static KNOWN: Mutex<Option<HashMap<String, Sound>>> = Mutex::new(None);
    if let Some(sound) = KNOWN
        .lock()
        .ok()
        .and_then(|known| known.as_ref()?.get(name).cloned())
    {
        return sound;
    }
    let romaji = romaji::romanize(&[name]).pop().unwrap_or_default();
    let full = simplify(if romaji.is_empty() { name } else { &romaji });
    let sound = Sound {
        skeleton: skeleton(&full),
        full,
    };
    if let Ok(mut known) = KNOWN.lock() {
        let known = known.get_or_insert_with(HashMap::new);
        if known.len() >= MAX_REMEMBERED {
            known.clear();
        }
        known.insert(name.to_owned(), sound.clone());
    }
    sound
}

fn pairs_in_common(left: &str, right: &str) -> f64 {
    let pairs = |text: &str| {
        let letters: Vec<char> = text.chars().collect();
        letters
            .windows(2)
            .map(|two| (two[0], two[1]))
            .collect::<Vec<_>>()
    };
    let mut left = pairs(left);
    let right = pairs(right);
    let total = left.len() + right.len();
    if total == 0 {
        return 0.0;
    }
    let common = right
        .iter()
        .filter(|pair| {
            left.iter()
                .position(|other| other == *pair)
                .map(|at| left.swap_remove(at))
                .is_some()
        })
        .count();
    common as f64 * 2.0 / total as f64
}

/// How much two names sound like the same, from 0 to 1. Names in the same script have to match in every sound.
pub(crate) fn similarity(left: &str, right: &str) -> f64 {
    // "堀江由衣" is "Yui Horie" in most catalogues.
    let swapped = |name: &str| {
        let words: Vec<&str> = name.split_whitespace().collect();
        (words.len() == 2).then(|| format!("{} {}", words[1], words[0]))
    };
    let direct = compare(left, right);
    if direct > 0.0 || !crate::matching::different_scripts(left, right) {
        return direct;
    }
    swapped(left)
        .map_or(0.0, |left| compare(&left, right))
        .max(swapped(right).map_or(0.0, |right| compare(left, &right)))
}

fn compare(left: &str, right: &str) -> f64 {
    let crosses = crate::matching::different_scripts(left, right);
    if !crosses && !(left.is_ascii() && right.is_ascii()) {
        return 0.0;
    }
    let (left, right) = (sound(left), sound(right));
    if left.full.is_empty() || right.full.is_empty() {
        return 0.0;
    }
    if left.full == right.full {
        return SAME;
    }
    let shortest = left
        .skeleton
        .chars()
        .count()
        .min(right.skeleton.chars().count());
    if !crosses || shortest < SHORTEST_SKELETON {
        return 0.0;
    }
    if left.skeleton == right.skeleton
        || pairs_in_common(&left.skeleton, &right.skeleton) >= MIN_ALIKE
    {
        ALIKE
    } else {
        0.0
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn the_same_name_in_another_writing_is_recognized() {
        for (left, right) in [
            ("青春コンプレックス", "Seishun Complex"),
            ("青春コンプレックス", "seisyun complex"),
            ("結束バンド", "kessoku band"),
            ("カラカラ", "Karakara"),
            ("堀江由衣", "Yui Horie"),
            ("バニラソルト", "Vanilla Salt"),
            ("米津玄師", "Kenshi Yonezu"),
            ("ずっと真夜中でいいのに。", "ZUTOMAYO"),
            ("夜に駆ける", "Yoru ni Kakeru"),
            ("宇多田ヒカル", "Hikaru Utada"),
        ] {
            eprintln!(
                "{left} = {right}: {:.2} {:?} {:?}",
                similarity(left, right),
                sound(left),
                sound(right)
            );
        }
        assert!(similarity("青春コンプレックス", "seisyun complex") >= ALIKE);
        assert!(similarity("青春コンプレックス", "Seishun Complex") >= ALIKE);
        assert!(similarity("結束バンド", "kessoku band") >= ALIKE);
        assert!(similarity("バニラソルト", "Vanilla Salt") >= ALIKE);
        assert!(similarity("堀江由衣", "Yui Horie") >= ALIKE);
        assert_eq!(similarity("seisyun complex", "Seishun Complex"), SAME);
    }

    #[test]
    fn other_names_are_not() {
        for (left, right) in [
            ("青春コンプレックス", "Distortion"),
            ("カラカラ", "Seishun Complex"),
            ("結束バンド", "SICK HACK"),
            ("Radio Love Song", "Rodeo Live Sang"),
            ("夜", "Yo"),
        ] {
            assert_eq!(similarity(left, right), 0.0, "{left} / {right}");
        }
    }
}
