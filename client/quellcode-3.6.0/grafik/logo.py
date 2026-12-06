from PIL import Image, ImageDraw
S=2048
def logo(size, bg=True):
    im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    if bg:
        d.rounded_rectangle([0,0,S-1,S-1], radius=int(S*0.23), fill=(15,17,21,255))
        d.rounded_rectangle([0,0,S-1,S-1], radius=int(S*0.23), outline=(42,46,55,255), width=int(S*0.018))
    # geometric N
    m=S*0.27; w=S*0.135; top=S*0.27; bot=S*0.73; L=m; R=S-m
    white=(237,239,243,255); blue=(76,141,255,255)
    d.polygon([(L+w*0.0,top),(L+w*1.0,top),(R,bot-0),(R-w,bot)],fill=blue)  # diagonal
    d.rectangle([L,top,L+w,bot],fill=white)
    d.rectangle([R-w,top,R,bot],fill=white)
    return im.resize((size,size),Image.LANCZOS)
logo(64).save('logo.png'); logo(128).save('icon128.png'); logo(256).save('icon.png'); logo(256).save('logo_hd.png')
prev=Image.new('RGBA',(620,300),(30,32,38,255)); 
for i,(s) in enumerate([256,128,64,32]):
    im=logo(s); prev.alpha_composite(im,(10+sum([256,128,64,32][:i])+i*20,20))
prev.save('preview.png')
