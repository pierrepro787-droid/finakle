import cv2, numpy as np, math
from PIL import Image, ImageDraw, ImageFilter

SRC='/mnt/user-data/uploads/D3AD0453-92AD-4803-95A5-B33356134C07.png'
OUT='/home/claude/mascot/out'
import os; os.makedirs(OUT,exist_ok=True)
S=3  # supersampling
DARK=(38,8,23,255); WHITE=(255,250,250,255); PINKIN=(130,76,92,255); TONGUE=(222,128,148,255)
RED=(214,32,56,255); BLUE=(96,178,235,255)

src=Image.open(SRC).convert('RGBA'); W,H=src.size
arr=np.array(src); rgb=arr[...,:3].astype(int); a=arr[...,3]

# ---- 1. effacer yeux + bouche (inpainting) -> visage neutre
dark=((rgb[...,0]<150)&(rgb[...,1]<110)&(a>200)).astype(np.uint8)
roi=np.zeros_like(dark); roi[500:800,230:570]=1
feat=dark*roi
n,lab,st,_=cv2.connectedComponentsWithStats(feat)
mask=np.zeros_like(dark)
for i in range(1,n):
    x,y,w,h,area=st[i]
    if area>1000 and not (x>=560):   # yeux + bouche (pas le trait de joue)
        mask[lab==i]=1
# la bouche contient aussi la langue rose : on prend l'enveloppe convexe
cnts,_=cv2.findContours(mask,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_SIMPLE)
filled=np.zeros_like(mask)
for c in cnts: cv2.fillPoly(filled,[cv2.convexHull(c)],1)
filled=cv2.dilate(filled,np.ones((9,9),np.uint8),iterations=2)
bgr=cv2.cvtColor(arr[...,:3],cv2.COLOR_RGB2BGR)
inp=cv2.inpaint(bgr,filled*255,19,cv2.INPAINT_TELEA)
inp=cv2.cvtColor(inp,cv2.COLOR_BGR2RGB)
# adoucir la zone retouchée (grain aquarelle)
blur=cv2.GaussianBlur(inp,(0,0),6)
soft=cv2.GaussianBlur(filled.astype(np.float32),(0,0),5)[...,None]
inp=(inp*(1-soft)+blur*soft).astype(np.uint8)
ring=cv2.dilate(filled,np.ones((61,61),np.uint8))-cv2.dilate(filled,np.ones((15,15),np.uint8))
okring=(ring>0)&(dark==0)&(rgb[...,0]>170)
ringmean=np.array([inp[...,c][okring].mean() for c in range(3)])
patchmean=np.array([inp[...,c][filled>0].mean() for c in range(3)])
shift=(ringmean-patchmean)
f2=cv2.GaussianBlur(filled.astype(np.float32),(0,0),14)[...,None]
inp=np.clip(inp.astype(np.float32)+shift*f2,0,255).astype(np.uint8)
base=np.dstack([inp,a]); base_img=Image.fromarray(base,'RGBA')
print('shift',shift)

# masque de peau pour teinter
skin=((rgb[...,0]>170)&(rgb[...,2]>=rgb[...,1]-3)&(a>200)).astype(np.float32)
skin[:470,:]=0
skin=cv2.GaussianBlur(skin,(0,0),3)

def tint(img,color,k):
    t=np.array(img).astype(np.float32)
    m=skin[...,None]*k
    for ch in range(3): t[...,ch]=t[...,ch]*(1-m[...,0])+color[ch]*m[...,0]
    return Image.fromarray(t.astype(np.uint8),'RGBA')

# ---- outils de dessin (sur-échantillonnés)
def bez(p0,p1,p2,p3,n=40):
    return [((1-t)**3*p0[0]+3*(1-t)**2*t*p1[0]+3*(1-t)*t*t*p2[0]+t**3*p3[0],
             (1-t)**3*p0[1]+3*(1-t)**2*t*p1[1]+3*(1-t)*t*t*p2[1]+t**3*p3[1]) for t in [i/n for i in range(n+1)]]
class Canvas:
    def __init__(s):
        s.im=Image.new('RGBA',(W*S,H*S),(0,0,0,0)); s.d=ImageDraw.Draw(s.im)
    def P(s,pts): return [(x*S,y*S) for x,y in pts]
    def poly(s,pts,fill): s.d.polygon(s.P(pts),fill=fill)
    def ell(s,cx,cy,rx,ry,fill=None,outline=None,width=0):
        s.d.ellipse([(cx-rx)*S,(cy-ry)*S,(cx+rx)*S,(cy+ry)*S],fill=fill,outline=outline,width=int(width*S))
    def stroke(s,pts,w,col=DARK):
        P=s.P(pts); s.d.line(P,fill=col,width=int(w*S),joint='curve')
        r=w*S/2
        for x,y in (P[0],P[-1]): s.d.ellipse([x-r,y-r,x+r,y+r],fill=col)
    def out(s): return s.im.resize((W,H),Image.LANCZOS)

def rot(pt,c,deg):
    r=math.radians(deg); x,y=pt[0]-c[0],pt[1]-c[1]
    return (c[0]+x*math.cos(r)-y*math.sin(r), c[1]+x*math.sin(r)+y*math.cos(r))

EL=(264,598); ER=(532,568)   # centres des yeux d'origine
MC=(405,705)                  # centre de la bouche

def lid_eye(cv,c,rx,ry,tilt_deg,lid_y_off,col=DARK):
    """Oeil ovale dont le haut est coupé par une paupière inclinée."""
    pts=[(c[0]+rx*math.cos(t),c[1]+ry*math.sin(t)) for t in [i*math.pi/30 for i in range(60)]]
    # on coupe en dessous de la droite de paupière
    ang=math.radians(tilt_deg)
    def below(p):
        x,y=p[0]-c[0],p[1]-c[1]
        return y*math.cos(ang)-x*math.sin(ang) >= lid_y_off
    cut=[]
    for p in pts:
        if below(p): cut.append(p)
        else:
            x,y=p[0]-c[0],p[1]-c[1]
            # projette le point sur la ligne de paupière
            yl=y*math.cos(ang)-x*math.sin(ang)
            d=lid_y_off-yl
            cut.append((p[0]+d*math.sin(ang)*-1*-1*0+ (-math.sin(ang))*d*-1*-1*0 + math.sin(ang)*d*-1*-1*0, p[1]))
    # approche plus simple: polygone rasterisé puis masque
    return pts

def eye_cut(cv,c,rx,ry,tilt_deg,lid,col=DARK):
    m=Image.new('L',cv.im.size,0); md=ImageDraw.Draw(m)
    md.ellipse([(c[0]-rx)*S,(c[1]-ry)*S,(c[0]+rx)*S,(c[1]+ry)*S],fill=255)
    # demi-plan sous la paupière
    a=math.radians(tilt_deg)
    ux,uy=math.cos(a),math.sin(a)       # direction de la ligne
    nx,ny=-uy,ux                         # normale (vers le bas)
    L=400
    p0=(c[0]-ux*L+nx*lid,c[1]-uy*L+ny*lid); p1=(c[0]+ux*L+nx*lid,c[1]+uy*L+ny*lid)
    p2=(p1[0]+nx*L,p1[1]+ny*L); p3=(p0[0]+nx*L,p0[1]+ny*L)
    hp=Image.new('L',cv.im.size,0); ImageDraw.Draw(hp).polygon([(x*S,y*S) for x,y in (p0,p1,p2,p3)],fill=255)
    m=Image.fromarray(np.minimum(np.array(m),np.array(hp)))
    layer=Image.new('RGBA',cv.im.size,col); cv.im.paste(layer,(0,0),m)
    return p0,p1,ux,uy,nx,ny

def finish(cv,img):
    return Image.alpha_composite(img,cv.out())

def happy(): return src.copy()

def mischievous():
    cv=Canvas()
    # yeux mi-clos, paupières descendantes vers le nez, regard en coin
    eye_cut(cv,EL,29,52,14,-6); eye_cut(cv,ER,31,54,-14,-6)
    cv.stroke([(EL[0]-40,EL[1]-14),(EL[0]+42,EL[1]+16)],9)
    cv.stroke([(ER[0]-42,ER[1]+16),(ER[0]+40,ER[1]-14)],9)
    for c,dx in ((EL,8),(ER,8)):   # reflet
        cv.ell(c[0]+dx,c[1]+22,7,9,fill=WHITE)
    # sourire en coin + fossette
    cv.stroke(bez((330,700),(385,775),(470,752),(512,662)),17)
    cv.stroke(bez((512,662),(520,655),(528,652),(536,655),8),9)
    cv.stroke([(318,692),(336,706)],9)
    img=tint(base_img,(240,150,170),0.18)
    return finish(cv,img)

def surprised():
    cv=Canvas()
    cv.ell(*EL,40,66,fill=DARK); cv.ell(*ER,43,68,fill=DARK)
    for c,r in ((EL,40),(ER,43)):
        cv.ell(c[0]-12,c[1]-24,15,19,fill=WHITE); cv.ell(c[0]+14,c[1]+26,7,8,fill=WHITE)
    cv.ell(MC[0],MC[1]+10,46,62,fill=DARK)
    cv.ell(MC[0],MC[1]+44,30,22,fill=PINKIN)
    cv.ell(MC[0],MC[1]+50,20,13,fill=TONGUE)
    # petits traits d'étonnement
    for dx,dy,ex,ey in ((-1,-1,-26,-18),(0,-1,0,-24),(1,-1,26,-18)):
        pass
    return finish(cv,base_img)

def scared():
    cv=Canvas()
    for c,r in ((EL,58),(ER,62)):
        cv.ell(*c,r,r+6,fill=WHITE,outline=DARK,width=9)
        cv.ell(c[0]+3,c[1]+4,10,13,fill=DARK)
        cv.ell(c[0]-1,c[1]-2,3.5,4.5,fill=WHITE)
    # bouche tremblante
    zig=[(335,722)]
    for i in range(1,8): zig.append((335+i*24, 722+(16 if i%2 else -14)))
    cv.stroke(zig,15)
    # goutte de sueur
    tx,ty=700,585
    drop=bez((tx,ty-46),(tx+8,ty-18),(tx+34,ty+8),(tx,ty+30),20)+bez((tx,ty+30),(tx-34,ty+8),(tx-8,ty-18),(tx,ty-46),20)
    cv.poly(drop,BLUE); cv.stroke(drop+[drop[0]],5,DARK)
    cv.ell(tx-9,ty+8,5,8,fill=WHITE)
    # petits traits de tremblement
    for y in (560,610,660):
        cv.stroke([(112,y),(96,y-12)],6); 
    img=tint(base_img,(190,225,215),0.32)
    return finish(cv,img)

def angry():
    cv=Canvas()
    eye_cut(cv,EL,30,56,38,-12); eye_cut(cv,ER,32,58,-38,-14)
    cv.stroke([(EL[0]-42,EL[1]-38),(EL[0]+38,EL[1]+18)],11)
    cv.stroke([(ER[0]-38,ER[1]+22),(ER[0]+44,ER[1]-38)],11)
    cv.ell(EL[0]+6,EL[1]+26,6,9,fill=WHITE); cv.ell(ER[0]+6,ER[1]+28,6,9,fill=WHITE)
    # bouche crispée, dents serrées
    cv.poly(bez((318,742),(350,672),(465,672),(500,742),24)+bez((500,742),(470,722),(350,722),(318,742),12),DARK)
    for i in range(5):
        x=340+i*32
        cv.poly([(x,700),(x+28,700),(x+28,718),(x,718)],WHITE)
    # veine de colère
    cx,cy=690,585
    for sx,sy in ((-1,-1),(1,-1),(-1,1),(1,1)):
        cv.stroke(bez((cx+sx*8,cy+sy*8),(cx+sx*8,cy+sy*30),(cx+sx*30,cy+sy*34),(cx+sx*34,cy+sy*14),10),9,RED)
    img=tint(base_img,(236,96,104),0.42)
    return finish(cv,img)

def chaos():
    cv=Canvas()
    # yeux fous : sclérotique, iris rouge, pupille minuscule, paupière furieuse
    for c,tilt,r in ((EL,38,60),(ER,-38,62)):
        cv.ell(*c,r,r+6,fill=WHITE,outline=DARK,width=9)
        cv.ell(c[0],c[1]+2,36,42,fill=RED)
        cv.ell(c[0],c[1]+2,10,24,fill=DARK)
        cv.ell(c[0]-12,c[1]-14,7,9,fill=WHITE)
    # sourcils/paupières lourdes pour l'air démoniaque
    cv.stroke([(EL[0]-66,EL[1]-50),(EL[0]+60,EL[1]+0)],14)
    cv.stroke([(ER[0]-62,ER[1]+4),(ER[0]+68,ER[1]-52)],14)
    # grand sourire dentelé
    top=bez((296,672),(380,700),(450,690),(530,640),30)
    bot=bez((530,640),(520,770),(360,805),(296,672),30)
    cv.poly(top+bot,DARK)
    cv.poly(bez((340,745),(400,780),(470,760),(505,700),16)+bez((505,700),(470,732),(400,745),(340,745),10),TONGUE)
    # dents en pointes (haut)
    for i in range(6):
        x0=318+i*35; y0=688-i*6
        cv.poly([(x0,y0),(x0+32,y0-4),(x0+16,y0+30)],WHITE)
    # étincelles
    for (x,y) in ((130,640),(120,760),(760,610)):
        cv.poly([(x,y-26),(x+8,y-8),(x+26,y),(x+8,y+8),(x,y+26),(x-8,y+8),(x-26,y),(x-8,y-8)],(255,212,59,255))
    img=tint(base_img,(150,28,70),0.45)
    return finish(cv,img)

EXPR={'happy':happy,'mischievous':mischievous,'surprised':surprised,'scared':scared,'angry':angry,'chaos':chaos}

def square(img,size):
    s=max(img.size); sq=Image.new('RGBA',(s,s),(0,0,0,0)); sq.paste(img,((s-img.width)//2,(s-img.height)//2))
    return sq.resize((size,size),Image.LANCZOS)

if __name__=='__main__':
    sheet=Image.new('RGBA',(3*512,2*512),(255,222,238,255))
    for i,(k,f) in enumerate(EXPR.items()):
        im=f(); m=square(im,512); m.save(f'{OUT}/{k}_512.png')
        square(im,128).save(f'{OUT}/{k}_128.png'); square(im,64).save(f'{OUT}/{k}_64.png')
        sheet.alpha_composite(m,((i%3)*512,(i//3)*512))
    sheet.convert('RGB').save(f'{OUT}/sheet.jpg',quality=90)
    print('ok')
