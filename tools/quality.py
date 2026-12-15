"""Normalize Chinese only. Keep the source headword, register, gender and POS distinct."""
import re
from opencc import OpenCC

simplify = OpenCC('t2s').convert
han = re.compile(r'[\u3400-\u9fff\U00020000-\U000323af]')
pos_names = dict(unknown='', n='名词', noun='名词', pn='专有名词', name='专有名词',
                 v='动词', verb='动词', adj='形容词', adjective='形容词', adv='副词', adverb='副词',
                 interjection='感叹词', conjunction='连词', pronoun='代词', preposition='介词',
                 prefix='前缀', suffix='后缀', phrase='短语', numeral='数词', abbreviation='缩写',
                 pron='代词', prep='介词', conj='连词', intj='感叹词', det='限定词', art='冠词', proverb='谚语', determiner='限定词')


def clean(lines):
    pairs = []
    for raw in lines:
        raw = simplify(raw)
        pos, sep, body = raw.partition('  ')
        if not sep:
            pos, body = '', raw
        pos = pos_names.get(pos.strip(), pos.strip())
        if '=' in pos or pos == '翻译':
            pos = ''
        for part in body.splitlines():
            text = part.split('==')[0].strip(' #*：\t')
            text = re.sub(r'^(?:简体中文|繁体中文|简体|繁体|正体中文|汉语|中文)\s*[:：]\s*', '', text)
            if not han.search(text) or text in ('中文翻译', '翻译栏'):
                continue
            text = re.sub(r'\s+', ' ', text).strip()
            text = re.sub(r'(?<=[一-鿿])\s*[,，]\s*(?=[一-鿿])', '，', text)
            match = re.match(r'^(n\.m|n\.f|n|v|adj|adv)\.\s*(?=[一-鿿（])', text)
            if match:
                label = {'n.m':'名词·阳性', 'n.f':'名词·阴性', **pos_names}[match[1]]
                if not pos or pos == label or label.startswith(pos + '·'):
                    pairs.append((label, text[match.end():]))
                    continue
            pairs.append((pos, text))
    known = {(p.split('·')[0], t.rstrip('。')) for p,t in pairs if '·' in p}
    labeled = {t.rstrip('。') for p,t in pairs if p}
    seen = set()
    result = []
    for pos, text in pairs:
        key = (pos, text.rstrip('。'))
        if key in seen or key in known or (not pos and key[1] in labeled):
            continue
        seen.add(key)
        result.append((pos + '  ' if pos else '') + text)
    return result


def examples_for(examples):
    result = []
    for line in examples:
        original, _, translation = line.partition('  ')
        original = original.strip()
        if original and not han.search(original):
            result.append((original + '  ' + simplify(translation.strip())).rstrip())
    return sorted(dict.fromkeys(result), key=lambda x: ('  ' not in x, len(x)))[:6]
