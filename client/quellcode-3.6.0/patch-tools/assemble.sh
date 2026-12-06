set -e
VER=${VER:-3.7.0}
cd /home/claude/build && rm -rf final && cp -r base final && cp -r out/com final/
mkdir -p final/com/norynex/invisreveal/onboard final/com/norynex/invisreveal/fix
cp -r /home/claude/addon/build/classes/java/main/com/norynex/invisreveal/onboard/. final/com/norynex/invisreveal/onboard/
cp -r /home/claude/addon/build/classes/java/main/com/norynex/invisreveal/fix/. final/com/norynex/invisreveal/fix/
mkdir -p final/com/norynex/invisreveal/extra && cp -r /home/claude/addon/build/classes/java/main/com/norynex/invisreveal/extra/. final/com/norynex/invisreveal/extra/
cp /home/claude/addon/src/main/resources/norynexclient-onboard.mixins.json final/
cp /home/claude/logo/logo.png final/assets/norynexclient/textures/gui/logo.png
cp /home/claude/logo/logo_hd.png final/assets/norynexclient/textures/gui/logo_hd.png
cp /home/claude/logo/icon128.png final/assets/norynexclient/icon.png
cp /home/claude/logo/icon.png final/icon.png
rm -f final/assets/norynexclient/font/OFL-Montserrat.txt
mkdir -p final/assets/norynexclient/textures/font && cp /home/claude/icons/icons.png final/assets/norynexclient/textures/font/icons.png
mkdir -p final/assets/minecraft/font
VER=$VER python3 finalize.py
rm -f final/com/norynex/invisreveal/mixin/KeyMappingMixin.class
cd final && rm -f ../norynex-client-$VER.jar && zip -q -X -r ../norynex-client-$VER.jar fabric.mod.json *.mixins.json icon.png assets META-INF com
echo built
