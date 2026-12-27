"""Static integrity gate for the committed catalogue and its resource graph (stdlib only)."""
from pathlib import Path
import hashlib
import json

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ASSETS=RES/'assets/dejvaxroadsigns'
catalog=json.loads((ROOT/'tools/sign_catalog.json').read_text(encoding='utf-8'))
all_json={p:json.loads(p.read_text(encoding='utf-8')) for p in RES.rglob('*.json')}
legacy={'stop','give_way','priority_road','no_entry','no_vehicles','speed_30','speed_50','speed_70','speed_90',
        'no_parking','no_stopping','mandatory_straight','mandatory_right','parking','pedestrian_crossing','warning'}
ids={row[0] for row in catalog}
assert len(ids)==len(catalog)==73 and legacy<=ids, 'Catalogue count or legacy IDs changed'
blocks=ids|{'blank_sign','sign_post','galvanized_post','dark_post','concrete_post','custom_sign'}
hashes=[]
for name in blocks:
    for folder in ['blockstates','items']:
        assert ASSETS/f'{folder}/{name}.json' in all_json, f'Missing {folder}: {name}'
    assert RES/f'data/dejvaxroadsigns/recipe/{name}.json' in all_json, f'Missing recipe: {name}'
    assert RES/f'data/dejvaxroadsigns/loot_table/blocks/{name}.json' in all_json, f'Missing drop: {name}'
for name in ids:
    hashes.append(hashlib.sha256((ASSETS/f'textures/block/{name}.png').read_bytes()).hexdigest())
    states=all_json[ASSETS/f'blockstates/{name}.json']['multipart']
    for facing in ['north','east','south','west']:
        for angle in range(4):
            for mount in ['none','steel','galvanized','dark','concrete']:
                state={'facing':facing,'angle':str(angle),'mount':mount}
                matches=[part for part in states if all(state[k]==v for k,v in part['when'].items())]
                assert len(matches)==2, f'{name}: state must contain a board and exactly one support: {state}'
                for part in matches:
                    model=part['apply']['model'].split(':')[1]
                    assert ASSETS/f'models/{model}.json' in all_json, f'Missing model {model}'
assert len(set(hashes))==len(hashes), 'Two signs have identical artwork'
for path,value in all_json.items():
    if '/models/' not in path.as_posix(): continue
    for ref in value.get('textures',{}).values():
        if ref.startswith('dejvaxroadsigns:'):
            assert (ASSETS/f'textures/{ref.split(":")[1]}.png').is_file(), f'Missing texture: {ref}'
    for element in value.get('elements',[]):
        assert all(0<=v<=16 for v in element['from']+element['to']), f'Invalid base geometry: {path}'
        assert all(a<b for a,b in zip(element['from'],element['to'])), f'Empty geometry: {path}'
for locale in ['cs_cz','en_us']:
    lang=all_json[ASSETS/f'lang/{locale}.json']
    assert all(f'block.dejvaxroadsigns.{name}' in lang for name in blocks), f'Missing {locale} block name'
    assert 'item.dejvaxroadsigns.sign_wrench' in lang
java=(ROOT/'src/main/java/cz/dejvax/roadsigns/SignCatalog.java').read_text(encoding='utf-8')
assert all(f'new Entry("{name}",' in java for name in ids), 'Regenerate catalogue Java'
print(f'PASS: {len(catalog)} distinct signs, {len(blocks)} blocks, {len(all_json)} JSON resources, all 5,840 sign states resolve.')
