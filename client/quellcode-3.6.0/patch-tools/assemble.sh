set -e
cd /home/claude/build && rm -rf final && cp -r base final && cp -r out/com final/
cp -r /home/claude/addon/build/classes/java/main/com/norynex/invisreveal/onboard final/com/norynex/invisreveal/
cp /home/claude/addon/src/main/resources/norynexclient-onboard.mixins.json final/
cp /home/claude/logo/logo.png final/assets/norynexclient/textures/gui/logo.png
cp /home/claude/logo/logo_hd.png final/assets/norynexclient/textures/gui/logo_hd.png
cp /home/claude/logo/icon128.png final/assets/norynexclient/icon.png
cp /home/claude/logo/icon.png final/icon.png
rm -f final/assets/norynexclient/font/OFL-Montserrat.txt   # liegt schon in META-INF/licenses
python3 - <<'PY'
import json
p='final/fabric.mod.json'; d=json.load(open(p,encoding='utf-8'))
d['version']='3.6.0'
if 'norynexclient-onboard.mixins.json' not in d['mixins']: d['mixins'].append('norynexclient-onboard.mixins.json')
d['description']=d['description'].replace('Menü: F7 oder /sbc.','Neues Design, Einführung im Hauptmenü. Menü: F7 oder /sbc.')
json.dump(d,open(p,'w',encoding='utf-8'),ensure_ascii=False,indent=2)
p='final/norynexclient-chat.mixins.json'; d=json.load(open(p))
d['client']=[c for c in d['client'] if c!='KeyMappingMixin']
json.dump(d,open(p,'w'),indent=2)
PY
rm -f final/com/norynex/invisreveal/mixin/KeyMappingMixin.class
cd final && rm -f ../norynex-client-3.6.0.jar && zip -q -X -r ../norynex-client-3.6.0.jar fabric.mod.json *.mixins.json icon.png assets META-INF com
echo built
