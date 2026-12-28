#!/usr/bin/env python3
"""Rebuilds lyrics-core/assets/japanese.dic, a reduced IPADIC with the readings that songs prefer.

    pip install ipadic==1.0.0
    python3 scripts/romaji/build_dictionary.py lyrics-core/assets/japanese.dic
"""
# decode MeCab's compiled ipadic: header, double array, tokens, features
import struct,ipadic,os,collections
d=open(os.path.join(ipadic.DICDIR,'sys.dic'),'rb').read()
magic,ver,typ,lexsize,lsize,rsize,dsize,tsize,fsize,_=struct.unpack('<10I',d[:40]);cs=d[40:72].strip(b'\0');pass
o=72;da=struct.unpack('<%di'%(dsize//4),d[o:o+dsize]);o+=dsize;tok=d[o:o+tsize];o+=tsize;feat=d[o:o+fsize]
base=da[0::2];check=[x&0xffffffff for x in da[1::2]]
import sys
out=[];stack=[(base[0],b'')]
enc=cs.decode()
while stack:
    b,k=stack.pop()
    n=base[b] if b<len(base) else 0
    if check[b]==b and n<0:
        v=-n-1;cnt=v&0xff;st=v>>8
        for i in range(cnt):
            l,r,pos,w,f,c=struct.unpack('<HHHhII',tok[(st+i)*16:(st+i)*16+16])
            e=feat.index(b'\0',f);out.append((k.decode(enc),l,r,w,feat[f:e].decode(enc)))
    for c in range(1,257):
        p=b+c
        if p<len(base) and check[p]==b: 
            stack.append((base[p],k+bytes([c-1])))
import struct,zlib,os,collections,sys,ipadic
lex=out
OUT=sys.argv[1]
PLAIN,PARTICLE,JOINS=0,1,2
JOINING={'た','だ','て','で','ない','なく','なかっ','なけれ','なきゃ','ぬ','ん','ず','う','よう','ます','まし','ませ','ましょ','たい','たく','たかっ','たけれ','ば','ちゃ','じゃ','たら','だら','たり','だり','ながら','き','る','れ','り','らしい','べき','べく','まい','つつ'}
def kana(s): return all('ぁ'<=c<='ヿ' for c in s)
best={}
for s,l,r,c,f in lex:
    p=f.split(',')
    if p[0]=='名詞' and p[1]=='固有名詞' and not (p[2]=='人名' and p[3]=='名' and len(s)<=3 and not kana(s)) and not(p[2]=='地域' and p[3]=='国') and s not in('東京','京都','大阪','横浜','渋谷','新宿','銀座','日本'): continue
    if len(s.encode())>60 or len(p)<9: continue
    read=p[7]
    if not kana(read): continue
    flag=PLAIN
    if p[0]=='助詞': flag=PARTICLE
    if p[0]=='助動詞' and p[6]!='だ' and p[6]!='です' and p[6]!='じゃ' and p[6]!='らしい': flag=JOINS
    if p[0]=='動詞' and p[1]=='接尾': flag=JOINS
    if p[0]=='助詞' and p[1]=='接続助詞' and s in('て','で','ば','ちゃ','じゃ','つつ','ながら'): flag=JOINS
    if p[0]=='名詞' and p[1]=='接尾' and p[2] not in('助数詞',): flag=JOINS
    if p[4] in('特殊・タ',): flag=JOINS
    if p[0]=='動詞' and p[1]=='非自立' and p[6] in('てる','でる','とく','どく','ちゃう','じゃう','てく','でく','ちまう','じまう','とる','てく','でく'): flag=JOINS
    if p[0]=='助動詞' and s in ('な',) and p[6]=='だ': flag=PLAIN
    # は in には, では and the like is still a particle
    if p[0]=='助詞' and len(s)>1 and s[-1] in 'はへ' : read=read[:-1]+{'は':'ワ','へ':'エ'}[s[-1]]
    if p[0]=='助詞' and s in('は','へ'): read={'は':'ワ','へ':'エ'}[s]
    if p[0]=='助詞' and s=='を': read='ヲ'
    k=(s,l,r,flag,read)
    if k not in best or c<best[k]: best[k]=c
words=collections.defaultdict(list)
for (s,l,r,fl,rd),c in best.items(): words[s].append([l,r,c,fl,rd])
# readings that songs prefer, by lowering what they cost
PREFER={'一人':'ヒトリ','二人':'フタリ','微笑み':'ホホエミ','側':'ソバ','傍':'ソバ','他':'ホカ','明日':'アシタ','昨日':'キノウ','今日':'キョウ','身体':'カラダ','何か':'ナニカ','夜':'ヨル','声':'コエ','君':'キミ','空':'ソラ','風':'カゼ','罪':'ツミ','涙':'ナミダ','躰':'カラダ','貴方':'アナタ','貴女':'アナタ','私':'ワタシ','僕':'ボク','俺':'オレ','今':'イマ','唇':'クチビル','心':'ココロ','永遠':'エイエン','地球':'チキュウ','中':'ナカ','外':'ソト','上':'ウエ','下':'シタ','前':'マエ','後':'アト','時':'トキ','人':'ヒト','日':'ヒ','間':'アイダ','方':'ホウ','家':'イエ','街':'マチ','町':'マチ','道':'ミチ','音':'オト','色':'イロ','光':'ヒカリ','手':'テ','目':'メ','瞳':'ヒトミ','頬':'ホオ','訳':'ワケ','故':'ユエ','術':'スベ','理由':'リユウ','大人':'オトナ','二つ':'フタツ','称え':'タタエ'}
FORCE={'一人':'ヒトリ','二人':'フタリ','独り':'ヒトリ','微笑み':'ホホエミ','僕等':'ボクラ','僕ら':'ボクラ','良い':'イイ','恋人達':'コイビトタチ','称え':'タタエ','表裏':'オモテウラ','御節介':'オセッカイ','お節介':'オセッカイ','堪えきれ':'コラエキレ','騒めく':'ザワメク','騒めき':'ザワメキ','放っとい':'ホットイ','番い':'ツガイ','何故':'ナゼ','何時か':'イツカ','何処か':'ドコカ','何処':'ドコ','此処':'ココ','貴方':'アナタ','貴女':'アナタ','運命':'ウンメイ','明日':'アシタ','哀しみ':'カナシミ','愛しい':'イトシイ','愛し':'アイシ','儚い':'ハカナイ','儚く':'ハカナク','刹那':'セツナ','煌めく':'キラメク','煌めき':'キラメキ','彷徨う':'サマヨウ','彷徨い':'サマヨイ','囁く':'ササヤク','囁き':'ササヤキ','眩しい':'マブシイ','躊躇い':'タメライ','黄昏':'タソガレ','木漏れ日':'コモレビ','足跡':'アシアト','眼差し':'マナザシ','温もり':'ヌクモリ','欠片':'カケラ','硝子':'ガラス','林檎':'リンゴ','悪戯':'イタズラ','欠伸':'アクビ','鼓動':'コドウ','君達':'キミタチ','何も':'ナニモ'}
miss=[]
for s,rd in PREFER.items():
    es=words.get(s,[])
    low=min([e[2] for e in es],default=6000)
    hit=[e for e in es if e[4]==rd]
    if hit:
        for e in hit: e[2]=min(e[2],low-200) if min(h[2] for h in hit)>low else e[2]
    else:
        miss.append(s);words[s].append([1285,1285,min(low-200,5000),0,rd])
for s,rd in FORCE.items():
    es=words.get(s,[]);low=min([e[2] for e in es],default=4000)
    keep=[e for e in es if e[4]==rd] or [[1285,1285,low,0,rd]]
    for e in keep: e[2]=min(e[2],low,3000)-2500
    words[s]=keep
GREET={'こんにちは':'コンニチワ','こんばんは':'コンバンワ','御伽話':'オトギバナシ'}
for s,rd in GREET.items(): words[s]=[[1285,1285,2000,0,rd]]
print('added',miss,len(words),sum(map(len,words.values())))
# columns: surfaces, counts, contexts, costs, flags, readings (one byte per kana, empty when the word is already kana)
S=sorted(words,key=lambda x:x.encode())
def kb(s,r):
    h=''.join(chr(ord(c)+96) if 'ぁ'<=c<='ゖ' else c for c in s)
    if h==r: return b''
    return bytes(ord(c)-0x30A0 for c in r)
cols=[bytearray() for _ in range(8)]
prev=b''
for s in S:
    b=s.encode();n=0
    while n<min(len(b),len(prev)) and b[n]==prev[n]: n+=1
    cols[0].append(n);cols[1].append(len(b)-n);cols[2]+=b[n:];prev=b
    es=words[s];assert len(es)<256;cols[3].append(len(es))
    for l,r,c,f,rd in es:
        cols[4]+=struct.pack('<HH',l,r);cols[5]+=struct.pack('<h',max(-32768,min(32767,c)))
        k=kb(s,rd);cols[6].append(f<<6|len(k)) if len(k)<64 else 1/0;cols[7]+=k
m=open(os.path.join(ipadic.DICDIR,'matrix.bin'),'rb').read()
L,R=struct.unpack('<HH',m[:4]);mat=m[4:]
blob=struct.pack('<4sIHH',b'JPR1',len(S),L,R)
for c in cols: blob+=struct.pack('<I',len(c))+bytes(c)
open(OUT,'wb').write(zlib.compress(blob+mat,9))
