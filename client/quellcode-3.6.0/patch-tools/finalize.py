import json, os
VER=os.environ.get('VER','3.7.0')
prov=json.load(open('/home/claude/icons/provider.json',encoding='utf-8'))
json.dump({"providers":[prov]},open('final/assets/minecraft/font/default.json','w',encoding='utf-8'),ensure_ascii=False,indent=1)
p='final/assets/norynexclient/font/ui.json'; d=json.load(open(p,encoding='utf-8'))
d['providers']=[prov]+[x for x in d['providers'] if x.get('file')!=prov['file']]
json.dump(d,open(p,'w',encoding='utf-8'),ensure_ascii=False,indent=1)
p='final/fabric.mod.json'; d=json.load(open(p,encoding='utf-8'))
d['version']=VER
ep=d['entrypoints']['client']
if 'com.norynex.invisreveal.extra.ExtraInit' not in ep: ep.append('com.norynex.invisreveal.extra.ExtraInit')
if 'norynexclient-onboard.mixins.json' not in d['mixins']: d['mixins'].append('norynexclient-onboard.mixins.json')
d['description']=d['description'].replace('Menü: F7 oder /sbc.','Neu: Info-HUD, Rüstungs-HUD, Tastenanzeige mit CPS, Haltbarkeits-Warnung, Stile (/nrxn), Einführung im Hauptmenü. Menü: F7 oder /sbc.')
json.dump(d,open(p,'w',encoding='utf-8'),ensure_ascii=False,indent=2)
p='final/norynexclient-chat.mixins.json'; d=json.load(open(p))
d['client']=[c for c in d['client'] if c!='KeyMappingMixin']
json.dump(d,open(p,'w'),indent=2)
