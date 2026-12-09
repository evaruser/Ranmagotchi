# Genera app/src/main/res/drawable/fondo_habitacion.xml (cuarto de Shampoo en perspectiva).
# Uso: python3 tools/gen_habitacion.py app/src/main/res/drawable/fondo_habitacion.xml
import sys
VX,VY=180,120
out=[]
def p(color,d,alpha=None,stroke=None,sw=None):
    a=f' android:fillAlpha="{alpha}"' if alpha else ''
    if stroke:
        out.append(f'    <path android:strokeColor="{color}" android:strokeWidth="{sw}" android:strokeLineCap="round" android:pathData="{d}"{a}/>')
    else:
        out.append(f'    <path android:fillColor="{color}" android:pathData="{d}"{a}/>')
def poly(pts): return 'M'+'L'.join(f'{x:.1f},{y:.1f}' for x,y in pts)+'Z'
def rect(x,y,w,h): return f'M{x},{y}h{w}v{h}h{-w}z'
def rrect(x,y,w,h,r): return f'M{x+r},{y}h{w-2*r}a{r},{r} 0 0 1 {r},{r}v{h-2*r}a{r},{r} 0 0 1 {-r},{r}h{-(w-2*r)}a{r},{r} 0 0 1 {-r},{-r}v{-(h-2*r)}a{r},{r} 0 0 1 {r},{-r}z'
def circ(x,y,r): return f'M{x-r},{y}a{r},{r} 0 1 0 {2*r},0a{r},{r} 0 1 0 {-2*r},0'
def ell(x,y,rx,ry): return f'M{x-rx},{y}a{rx},{ry} 0 1 0 {2*rx},0a{rx},{ry} 0 1 0 {-2*rx},0'
BL,BR,BT,BB=40,320,40,205   # back wall
# --- ceiling (wooden planks) ---
p('#FFE9C99A',poly([(0,0),(360,0),(BR,BT),(BL,BT)]))
d=''
for xb in range(BL+20,BR,20):
    xf=VX+(xb-VX)*1.5
    d+=f'M{xb},{BT}L{xf:.1f},0'
p('#FFC79E68',d,stroke=True,sw=0.8)
# cross beams
for t in (0.35,0.7):
    y=BT*(1-t); xl=BL*(1-t); xr=BR+(360-BR)*t
    p('#FFB07A43',poly([(xl,y-1.6),(xr,y-1.6),(xr,y+1.6),(xl,y+1.6)]))
# cornice
p('#FF9C6A3C',poly([(0,0),(BL,BT),(BR,BT),(360,0),(360,2),(BR+1,BT+3),(BL-1,BT+3),(0,2)]))
# --- side walls & back wall ---
p('#FFF3E3C0',poly([(0,0),(BL,BT),(BL,BB),(0,250)]))
p('#FFF3E3C0',poly([(360,0),(BR,BT),(BR,BB),(360,250)]))
p('#FFFBF1DA',rect(BL,BT+3,BR-BL,BB-BT-3))
# polka dots (pink stars feeling)
d=''
for j,y in enumerate(range(52,200,14)):
    for x in range(BL+8+(7 if j%2 else 0),BR,14): d+=circ(x,y,1.1)
p('#FFF2B8C2',d)
d=''
for j,y in enumerate(range(30,240,16)):
    for t in (0.3,0.75):
        if y>BT*(1-0) and False: pass
    x1=BL*0.45; x2=360-(360-BR)*0.45
    if 10<y<225: d+=circ(x1,y,1.1)+circ(x2,y,1.1)
p('#FFEBAEB9',d)
# corner shading
p('#22000000',poly([(BL,BT+3),(BL+4,BT+3),(BL+4,BB),(BL,BB)]))
p('#22000000',poly([(BR-4,BT+3),(BR,BT+3),(BR,BB),(BR-4,BB)]))
# --- floor (wooden planks, perspective) ---
p('#FFD9A066',poly([(0,250),(BL,BB),(BR,BB),(360,250),(360,300),(0,300)]))
d=''
for xb in range(BL+14,BR,14):
    xf=VX+(xb-VX)*(300-VY)/(BB-VY)
    d+=f'M{xb},{BB}L{xf:.1f},300'
p('#FFB97C44',d,stroke=True,sw=0.9)
d=''
for y in (214,228,246,268,292):
    d+=f'M0,{y}H360'
p('#55B97C44',d,stroke=True,sw=0.6)
# baseboard
p('#FFA8703E',poly([(BL,BB-3),(BR,BB-3),(BR,BB+1),(BL,BB+1)]))
p('#FFA8703E',poly([(0,246),(BL,BB-3),(BL,BB+1),(0,250)]))
p('#FFA8703E',poly([(360,246),(BR,BB-3),(BR,BB+1),(360,250)]))
# sunlight on floor
p('#FFFFFFFF',poly([(140,BB+2),(222,BB+2),(250,250),(115,250)]),alpha='0.22')
# --- window ---
WX,WY,WW,WH=132,62,90,78
p('#FF9C6A3C',rect(WX-4,WY-4,WW+8,WH+8))
p('#FFB8E2F2',rect(WX,WY,WW,WH))
p('#FFDDF3E4',rect(WX,WY+38,WW,WH-38))
p('#FFA7D47A',f'M{WX},{WY+WH}V{WY+52}q12,-10 24,-4q14,-12 30,-2q12,-8 24,0q8,-3 12,2V{WY+WH}z')
p('#FF7FB85A',f'M{WX},{WY+WH}V{WY+62}q16,-8 32,0q14,-6 28,0q16,-7 30,2V{WY+WH}z')
p('#FFFFFFFF',ell(WX+22,WY+20,12,5),alpha='0.8')
p('#FFC97B4E',rect(WX,WY,WW,9))      # roller blind
p('#FFF6EEDD',rect(WX+WW/2-1.5,WY,3,WH))
p('#FFF6EEDD',rect(WX,WY+WH-3,WW,3))
p('#FFF6EEDD',rect(WX-6,WY+WH+4,WW+12,4))  # sill
# curtains + rod
p('#FF7A4A2A',rect(WX-22,WY-9,WW+44,3))
for cx,sgn in ((WX-20,1),(WX+WW+4,-1)):
    p('#FFE5677F',f'M{cx},{WY-6}h16v{WH*0.55+3}l{2*sgn},{WH*0.5}h-20l{2*sgn},-{WH*0.5}z')
    p('#FFF39AAB',f'M{cx+4},{WY-6}h3v{WH+5}h-3z')
    p('#FFF39AAB',f'M{cx+10},{WY-6}h2v{WH+5}h-2z')
    p('#FFD4506B',rect(cx-1,WY+WH*0.55,18,3))
# small frames on wall
p('#FF9C6A3C',rect(246,92,16,14)); p('#FFFCE5B8',rect(248,94,12,10))
p('#FFF6D365',rect(262,70,8,10)); p('#FFF6D365',rect(271,74,8,9))
# --- desk ---
p('#FFF5F2EA',rect(124,152,104,6))
p('#FFE2DCCF',rect(124,158,104,2))
p('#FFF5F2EA',rect(192,160,34,44)); p('#FFD8D1C2',f'M192,174H226M192,188H226'.replace('M','M'),stroke=True,sw=0.8)
p('#FFB0A89A',rect(206,166,6,1.6)+rect(206,180,6,1.6)+rect(206,194,6,1.6))
p('#FFE2DCCF',rect(127,160,4,44))
# books & lamp
for i,c in enumerate(['#FFE57373','#FF64B5F6','#FFFFD54F','#FF81C784','#FFBA68C8','#FFFF8A65']):
    h=14+(i%3)*2
    p(c,rect(196+i*4.2,152-h,3.6,h))
p('#FF6E8B7A',rect(138,148,12,4))
p('#FF6E8B7A',f'M143,148L150,134',stroke=True,sw=2)
p('#FF6E8B7A',f'M150,134L142,128',stroke=True,sw=2)
p('#FF8FA99A',f'M133,129q8,-8 18,0z')
p('#FFF8F1A0',ell(142,130,6,1.5),alpha='0.9')
# chair
p('#FF4A4A52',f'M171,182V200',stroke=True,sw=2.2)
p('#FF4A4A52',f'M160,203L182,203M163,206L179,200M179,206L163,200',stroke=True,sw=1.6)
p('#FFE8743B',rrect(161,148,22,26,4))
p('#FFF08A54',rrect(164,151,16,10,3))
p('#FFD35F28',rrect(157,174,30,7,3))
# --- dresser (left back corner) ---
p('#FFC8844F',rect(46,148,50,57))
p('#FFB06F3E',rect(46,146,52,4))
for y in (152,169,186):
    p('#FFD99A63',rect(49,y,44,15))
    p('#FF7A4A2A',circ(71,y+7.5,1.3))
p('#FFE9C99A',rect(54,134,16,12)); p('#FFDB8A5C',rect(74,138,14,8))
# pendant lamp (left of the ceiling slot)
p('#FF3A3A48',f'M104,0V30',stroke=True,sw=1)
p('#FF2F3A5A',f'M91,38q13,-16 26,0z')
p('#FFFFF2B0',ell(104,38,9,2.2),alpha='0.9')
# --- bed (right) ---
p('#FFB8763F',rect(246,150,64,55))      # headboard
p('#FFCB8A52',rect(250,154,56,8))
p('#FFFAFAF5',rrect(252,170,52,12,5))   # pillow
p('#FFE77F95',poly([(244,184),(312,184),(334,238),(238,238)]))
p('#FFF29BAD',poly([(248,186),(308,186),(314,200),(246,200)]))
p('#FFD9637C',poly([(238,238),(334,238),(334,262),(238,262)]))
d=''.join(f'M{x},238V262' for x in range(244,334,7))
p('#FFC85068',d,stroke=True,sw=0.8)
# --- plaid wardrobe on right wall ---
p('#FFF6C98A',poly([(324,24),(360,-6),(360,288),(324,252)]))
d=''
for i in range(1,6):
    t=i/6; xs=324+36*t
    d+=f'M{xs:.1f},{24-30*t:.1f}L{xs:.1f},{252+36*t:.1f}'
p('#88E48A3C',d,stroke=True,sw=3)
d=''
for y in range(40,250,22):
    d+=f'M324,{y}L360,{120+(y-120)*1.25:.1f}'
p('#66E48A3C',d,stroke=True,sw=3)
p('#FFFFFFFF',poly([(324,24),(327,22),(327,254),(324,252)]),alpha='0.7')
# --- rug + cushion ---
p('#FFF7F3EA',poly([(96,226),(262,226),(292,282),(62,282)]))
p('#FFE6DED0',poly([(96,226),(262,226),(292,282),(62,282)]),stroke=True,sw=1.2)
p('#FF5C5F95',ell(92,268,20,7))
p('#FF7C80B5',ell(92,266,15,4))
out_xml='<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="360dp" android:height="300dp" android:viewportWidth="360" android:viewportHeight="300">\n'+'\n'.join(out)+'\n</vector>\n'
open(sys.argv[1],'w').write(out_xml)
