import json
prov=json.load(open('/home/claude/icons/provider.json',encoding='utf-8'))
json.dump({"providers":[prov]},open('final/assets/minecraft/font/default.json','w',encoding='utf-8'),ensure_ascii=False,indent=1)
p='final/assets/norynexclient/font/ui.json'; d=json.load(open(p,encoding='utf-8'))
d['providers']=[prov]+[x for x in d['providers'] if x.get('file')!=prov['file']]
json.dump(d,open(p,'w',encoding='utf-8'),ensure_ascii=False,indent=1)
p='final/fabric.mod.json'; d=json.load(open(p,encoding='utf-8'))
d['version']='3.6.0'
if 'norynexclient-onboard.mixins.json' not in d['mixins']: d['mixins'].append('norynexclient-onboard.mixins.json')
d['description']=d['description'].replace('Menü: F7 oder /sbc.','Neues Design mit Stilen (/nrxn), Einführung im Hauptmenü. Menü: F7 oder /sbc.')
json.dump(d,open(p,'w',encoding='utf-8'),ensure_ascii=False,indent=2)
p='final/norynexclient-chat.mixins.json'; d=json.load(open(p))
d['client']=[c for c in d['client'] if c!='KeyMappingMixin']
json.dump(d,open(p,'w'),indent=2)
