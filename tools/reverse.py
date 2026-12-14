"""Index complete short senses of the bundled CC-CEDICT / CFDICT by entry ID."""
from pathlib import Path
import gzip, sqlite3, re, unicodedata
from collections import defaultdict

assets = Path(__file__).resolve().parents[1] / 'app/src/main/assets'

def build():
    db = sqlite3.connect(':memory:')
    db.deserialize(gzip.open(assets/'dict.db.gz').read())
    preferred = dict(zip('1go 1pain 2pain 2etre 2aller 2suivre 1see 1saw 1child 1be 1run 1eat 2manger 1have 2avoir 1write 1take 1make 1come 1do 1get 1say 1read 1know 1give 1think 1speak 1find 1drink 1buy 1sleep 1swim 1fly 1work 1walk 1book 2faire 2prendre 2voir 2venir 2dire 2pouvoir 2vouloir 2savoir 2lire 2ecrire 2parler 2boire 2aimer'.split(),
                         '去 疼痛 面包 是 去 跟随 看见 锯 孩子 是 跑 吃 吃 有 有 写 拿 做 来 做 得到 说 读 知道 给 想 说 找到 喝 买 睡觉 游泳 飞 工作 走 书 做 拿 看见 来 说 能 想 知道 读 写 说 喝 爱'.split(), strict=True))
    index = defaultdict(list)
    for id_, src, zh, gloss in db.execute('select id,src,simp,gloss from entries where src in (1,2)'):
        for rank, part in enumerate(re.split('[;\n]', gloss)):
            part = re.sub(r'\s*\([^()]*\)$','',part.strip()).strip()
            if src == 1:
                part = re.sub(r'^(?:to|a|an) ', '', part)
            if len(part)<2 or not re.fullmatch('[a-zà-ÿœæ-]+',part): continue
            key = ''.join(c for c in unicodedata.normalize('NFD',part.replace('œ','oe').replace('æ','ae')) if not unicodedata.combining(c))
            key = str(src)+key
            index[key].append((-1 if preferred.get(key)==zh else rank,len(zh),id_,part))
    with (assets/'reverse.tsv').open('w', encoding='utf8',newline='\n') as f:
        for key in sorted(index):
            hits = sorted(set(index[key]))[:24]
            print(key, *(f'{word}:{id_}' for _,_,id_,word in hits),sep='\t',file=f)
    print(len(index))

if __name__ == '__main__':
    build()
