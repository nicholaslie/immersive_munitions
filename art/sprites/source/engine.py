"""Tiny ray-marched surface-of-revolution renderer -> posterized pixel art (64x64).
Objects are described by an outer radial profile (y,r in px, axis = +y), an optional open cavity, and material zones."""
import math
import numpy as np
from PIL import Image

def hexc(s): return tuple(int(s[i:i+2],16) for i in (1,3,5))
RAMPS = {k:[hexc(c) for c in v] for k,v in {
 'brass' :['#3b2a1d','#5c432f','#8c5f3a','#af794f','#d7aa5e','#eec168','#fbdc7d','#fff9bf'],
 'copper':['#34190f','#5a2e1c','#86432a','#ad5a37','#cf764b','#e8976a','#f8bb94','#ffe0c8'],
 'red'   :['#2a0707','#520d0d','#7f1414','#a81c1c','#cf2a27','#ea4a3c','#fb7a62','#ffb8a3'],
 'grey'  :['#26272c','#3d3f46','#585b63','#767a84','#989ca7','#b9bdc7','#d8dbe3','#f4f6fb'],
 'olive' :['#20261a','#363f27','#4d5a38','#677649','#84965f','#a3b57c','#c3d49e','#e3efc6'],
 'steel' :['#0c0c0e','#1a1a1f','#26262d','#34343d','#45454f','#5a5a66','#76768a','#a0a0b4'],
 'alu'   :['#202326','#34383d','#50565c','#6f767c','#8d949b','#aab1b7','#dce1e4','#f1f4f6'],   # the 40mm's case
 'plastic':['#2a2b2e','#45474c','#64676d','#878a91','#a9acb2','#c8cacf','#e2e3e6','#f7f7f8'],   # the 12 gauge's shot cup
 'lead'  :['#1a1c21','#22252d','#2b2e38','#373b47','#474c5c','#5c6277','#6b728a','#7a829b'],   # IE's lead (its nugget and ingot)
 'khaki' :['#231c12','#3a2f1e','#54452c','#6f5c3b','#8c7650','#a99268','#c6b088','#e2d2b0'],   # the RPG round's paper booster
 'blue'  :['#0b1a33','#132a52','#1c3d75','#265298','#3569b8','#4f86d1','#7aa7e6','#b3cdf5'],   # the stream capacitor cell's bands
 'orange':['#3a1a05','#5e2b08','#87400c','#ad5612','#d06e1a','#ea8b2e','#f7ad5c','#ffd49a'],   # the high power capacitor cell's bands
 'brown' :['#1a0f07','#2c1a0c','#432812','#5b3719','#744722','#8f5a2d','#ab723f','#c99059'],   # the chemical's fuel band
 'violet':['#1c0d26','#2e1640','#43215c','#5a2d7a','#743d99','#9054b5','#ad78cf','#cfa8e6'],   # Zero Contact's incendiary rings
 # Zero Contact's ball jackets: gilding metal (a warm gold between our copper and the brass case) and copper-clad steel
 'gilding':['#36210f','#5c381a','#875528','#b07338','#d4934c','#e9b066','#f7cd8d','#fff0cc'],
 'clad'  :['#1d1411','#30221c','#47332a','#61463a','#7c5b4c','#977262','#b38d7e','#d0ada0'],
 # solid copper bullets (RIP, TAC-X): polished, brighter and pinker than a copper jacket
 'solid_copper':['#3e150b','#6c2714','#9c3a1e','#c64f29','#e86a3a','#ff8c58','#ffb58c','#ffe3d0'],
 # painted tips and rings: brighter and purer than the copper under it
 'paint_red'   :['#3a0306','#66060b','#940a12','#c20f19','#e81822','#ff3a3f','#ff6f70','#ffaeae'],
 'paint_orange':['#472300','#763b00','#a35400','#cf6f00','#f28c00','#ffab1f','#ffc757','#ffe39a'],
 'paint_green' :['#05280b','#0a4515','#0f6420','#16852c','#1fa83a','#38c952','#6be27f','#acf5b7'],
}.items()}
MATS = list(RAMPS)

def norm(v): v=np.array(v,float); return v/np.linalg.norm(v)
LIGHT_W = norm([-0.50,0.62,0.62]); FILL_W = norm([0.9,-0.35,0.35])   # light lives in the upright 'world' frame

def Rx(a): c,s=math.cos(a),math.sin(a); return np.array([[1,0,0],[0,c,-s],[0,s,c]])
def Ry(a): c,s=math.cos(a),math.sin(a); return np.array([[c,0,s],[0,1,0],[-s,0,c]])
def Rz(a): c,s=math.cos(a),math.sin(a); return np.array([[c,-s,0],[s,c,0],[0,0,1]])
class View:
    def __init__(self,R,cam): self.R=R; self.cam=cam
_cam_side = Rx(math.radians(14)) @ Ry(math.radians(-30))
VIEW_UP   = View(Rx(math.radians(19)),Rx(math.radians(19)))
VIEW_CASE = View(Rx(math.radians(29)),Rx(math.radians(29)))      # steeper look-down so the open mouth reads
VIEW_CRIMP= View(Rx(math.radians(33)),Rx(math.radians(33)))
VIEW_SIDE = View(_cam_side @ Rz(math.radians(-90)),_cam_side)    # mouth to the right, turned toward camera

class Obj:
    """center: the height (before scale) placed at the middle of the render. Parts of one cartridge (casing,
    projectile, round) pass the round's height, so they land on the same pixels; by default an object is centred
    on itself. base: where the object's solid starts (a projectile's base sits above 0)."""
    def __init__(self, pts, zones, wall=0.0, floor=0.0, crimp=False, scale=1.0, center=None):
        pts=sorted(pts); ys=np.array([p[0] for p in pts],float); rs=np.array([p[1] for p in pts],float)
        ys=np.maximum.accumulate(ys+np.arange(len(ys))*1e-4)
        self.ys,self.rs=ys*scale,rs*scale; self.H=self.ys[-1]; self.base=self.ys[0]
        self.C=(center if center is not None else ys[-1])*scale
        self.zones=[(a*scale,b*scale,m) for a,b,m in zones]
        self.wall=wall*scale; self.floor=floor*scale; self.crimp=crimp
    def r_out(self,Yo): return np.interp(Yo,self.ys,self.rs)
    def sdf(self,X,Y,Z):
        Yo=Y+self.C/2; rho=np.hypot(X,Z); r=self.r_out(Yo)
        d=np.maximum(np.maximum(rho-r,self.base-Yo),Yo-self.H)
        if self.wall>0:
            rin=np.maximum(r-self.wall,0.0)
            d=np.maximum(d,-np.maximum(rho-rin,self.floor-Yo))
        return d
    def mat_at(self,Yo):
        # each point takes the zone it's in (later zones win); a point outside every zone (a rim's top face, a gap
        # between zones) takes the nearest zone's material, not the first ramp (brass)
        m=np.full(Yo.shape,-1,int)
        for a,b,name in self.zones: m[(Yo>=a)&(Yo<=b+1e-6)]=MATS.index(name)
        nearest=np.zeros(Yo.shape,int); bd=np.full(Yo.shape,np.inf)
        for a,b,name in self.zones:
            d=np.maximum(np.maximum(a-Yo,Yo-b),0.0)
            closer=d<bd; nearest=np.where(closer,MATS.index(name),nearest); bd=np.where(closer,d,bd)
        return np.where(m<0,nearest,m)

def render(obj, view, W=96, step=0.5, extent=62):
    R=view.R; LIGHT=view.cam@LIGHT_W; FILL=view.cam@FILL_W; HALF=norm(LIGHT+[0,0,1])
    c=(np.arange(W)+0.5)-W/2
    sx,sy=np.meshgrid(c,-c)                       # screen x right, y up
    sx=sx.ravel(); sy=sy.ravel(); M=sx.size
    ds=np.arange(extent,-extent,-step); N=ds.size
    S=np.stack([np.repeat(sx[:,None],N,1),np.repeat(sy[:,None],N,1),np.repeat(ds[None,:],M,0)],-1)   # M,N,3
    P=S@R                                           # R^T applied (row-vector form): P = R^T S
    inside=obj.sdf(P[...,0],P[...,1],P[...,2])<0
    hit=inside.any(1); first=inside.argmax(1); first=np.maximum(first,1)
    idx=np.arange(M)
    lo=ds[first-1]*np.ones(M); hi=ds[first]*np.ones(M)       # lo=outside, hi=inside
    def pt(d): 
        s=np.stack([sx,sy,d],-1); return s@R
    for _ in range(10):
        mid=(lo+hi)/2; p=pt(mid); ins=obj.sdf(p[:,0],p[:,1],p[:,2])<0
        hi=np.where(ins,mid,hi); lo=np.where(ins,lo,mid)
    dh=(lo+hi)/2; Ph=pt(dh); X,Y,Z=Ph[:,0],Ph[:,1],Ph[:,2]
    e=0.05
    g=np.stack([obj.sdf(X+e,Y,Z)-obj.sdf(X-e,Y,Z),obj.sdf(X,Y+e,Z)-obj.sdf(X,Y-e,Z),obj.sdf(X,Y,Z+e)-obj.sdf(X,Y,Z-e)],-1)
    g/=np.maximum(np.linalg.norm(g,axis=1,keepdims=True),1e-9)
    n=g@R.T                                           # to screen space
    Yo=Y+obj.C/2; rho=np.hypot(X,Z)
    diff=np.clip(n@LIGHT,0,1); spec=np.clip(n@HALF,0,1)**34; fill=np.clip(n@FILL,0,1)
    t=0.14+0.66*diff+0.13*fill+0.30*spec
    if obj.wall>0:                                   # open mouth: inner walls fall into shadow with depth
        rin=np.maximum(obj.r_out(Yo)-obj.wall,0)
        cav=(rho<=rin+0.2)&(Yo<obj.H-0.25)
        depth=np.clip((obj.H-Yo)/max(obj.H-obj.floor,1),0,1)
        t=np.where(cav,0.03+0.20*diff*(1-depth)**1.5,t)
    if obj.crimp:                                    # folded star crimp on a shotshell top
        # 8 folds: alternate folds lit and shaded, a dark crease between each, and the dark dimple where they meet
        top=(Yo>obj.H-0.35)&(n[:,1]>0.5)
        rf=np.clip(rho/np.maximum(obj.r_out(Yo),1e-3),0,1)
        a=(np.arctan2(Z,X)+math.pi)/(2*math.pi/8); f=a-np.floor(a); lit=np.floor(a).astype(int)%2==0
        crease=(np.minimum(f,1-f)<0.11)&(rf>0.22)
        # own tones, not a darkening of the top's lighting (it faces away from the light and would go all black)
        tc=np.where(lit,0.62,0.40)*(0.7+0.3*rf)+0.12*diff
        tc=np.where(crease,0.2,tc)
        tc=np.where(rf<0.22,0.06,tc)
        t=np.where(top,tc,t)
    mat=obj.mat_xyz(X,Y,Z) if hasattr(obj,'mat_xyz') else obj.mat_at(Yo)   # per hit (parts side by side) or by height
    ang_all=np.arctan2(Z,X)
    fl=getattr(obj,'flutes','red')                   # plastic hull flutes (a shotgun hull sets its own ramp; None: none)
    if fl: t=t+np.where(mat==MATS.index(fl),0.075*np.sin(ang_all*10),0.0)
    ramp_i=np.clip(np.floor(t*8),0,7).astype(int)
    img=np.zeros((M,4),np.uint8)
    cols=np.array([RAMPS[m] for m in MATS])          # K,8,3
    img[:,:3]=cols[mat,ramp_i]; img[:,3]=np.where(hit,255,0)
    # inner-edge detection: darken the farther pixel at depth discontinuities (flanges, steps, lip)
    depth_map=np.where(hit,dh,-1e9).reshape(W,W); alpha=hit.reshape(W,W)
    ridx=ramp_i.reshape(W,W).copy(); matg=mat.reshape(W,W)
    # a flat top seen from above gets 1/tan(tilt) deeper every row, which isn't a step: keep the threshold above
    # that (and scale it with the sprite size, through the march step)
    tilt=max(math.asin(min(abs(R[2,1]),1.0)),math.radians(5))
    step_thr=max(1.6*step/0.5,1.3/math.tan(tilt))
    for dy,dx in ((0,1),(1,0),(0,-1),(-1,0)):
        nb=np.roll(np.roll(depth_map,dy,0),dx,1)
        occl=alpha&(nb>depth_map+step_thr)&(np.roll(np.roll(alpha,dy,0),dx,1))
        ridx=np.where(occl,np.maximum(ridx-3,0),ridx)
    # silhouette outline: dark on bottom/right, a notch lighter on top/left
    out=np.zeros((W,W,4),np.uint8); a=alpha
    up=~np.roll(a,1,0); left=~np.roll(a,1,1); down=~np.roll(a,-1,0); right=~np.roll(a,-1,1)
    for yy in (0,W-1): up[0]=True; down[W-1]=True
    edge=a&(up|left|down|right)
    ridx=np.where(edge&(down|right),0,np.where(edge,np.minimum(ridx,1),ridx))
    rgb=cols[matg,ridx]
    out[...,:3]=rgb; out[...,3]=np.where(a,255,0)
    # drop isolated pixels
    nbc=sum(np.roll(a,s,ax).astype(int) for ax in (0,1) for s in (1,-1))
    out[...,3]=np.where(a&(nbc==0),0,out[...,3])
    return Image.fromarray(out,'RGBA')

def fit64(img, margin=1):
    """crop to 64x64 centred on the sprite's bounding box; returns (img64, needs_shrink_factor)"""
    bb=img.getbbox(); w,h=bb[2]-bb[0],bb[3]-bb[1]
    if max(w,h)>64-2*margin: return None,(64-2*margin)/max(w,h)
    cx,cy=(bb[0]+bb[2])//2,(bb[1]+bb[3])//2
    out=Image.new('RGBA',(64,64),(0,0,0,0)); out.paste(img.crop((cx-32,cy-32,cx+32,cy+32)),(0,0)); return out,1.0

def make_set(build, view, size=64, s0=1.0, frame='round', loose=('seated',)):
    """build(scale)->{part: Obj}; every part is rendered with the same view and cropped with the frame part's
    size x size box (its bounding box, centred), so the parts line up pixel for pixel. Profiles are laid out for
    64px, so a bigger size scales them up. Shrinks until every part fits, except the loose ones (previews that
    may run past the frame)."""
    k=size/64; s=s0*k; half=size//2
    for _ in range(6):
        objs=build(s); ims={n:render(o,view,W=int(96*k),step=0.5*k,extent=62*k) for n,o in objs.items()}
        bb=ims[frame].getbbox(); cx,cy=(bb[0]+bb[2])//2,(bb[1]+bb[3])//2
        box=(cx-half,cy-half,cx+half,cy+half)
        worst=1.0
        for name,im in ims.items():       # every part must sit inside the box with a 1px margin
            if name in loose: continue
            b=im.getbbox()
            if b is None: continue
            over=max(box[0]+1-b[0],b[2]-(box[2]-1),box[1]+1-b[1],b[3]-(box[3]-1),0)
            if over>0: worst=min(worst,(size-2-2*over)/(size-2))
        if worst>=1.0: return {k:im.crop(box) for k,im in ims.items()}
        s*=worst*0.995
    return {k:im.crop(box) for k,im in ims.items()}

def make_icon(build, view, size=128, fill=0.86, top=0):
    """An inventory icon: build(scale)->Obj drawn on its own, as big as fits in the area from row `top` down (the
    caliber label sits above it) and at most `fill` of the image across or down, centred across and centred in that
    area. Same camera and lighting as the matched sprites, but drawn at the bigger size (not upscaled)."""
    max_h=min(fill*size,size-top-2); max_w=fill*size
    s=size/64; im=None
    for _ in range(4):
        o=build(s); o.C=o.base+o.H                       # centre the object on itself, not on the round
        im=render(o,view,W=int(size*1.6),step=0.5*s,extent=size)
        bb=im.getbbox(); w,h=bb[2]-bb[0],bb[3]-bb[1]
        k=min(max_h/h,max_w/w)
        if 0.99<=k<=1.0+1.0/max(w,h): break
        s*=k*0.998
    bb=im.getbbox(); cx=(bb[0]+bb[2])//2; h=bb[3]-bb[1]
    y0=bb[1]-(top+(size-top-h)//2)                       # its top row lands so it's centred below `top`
    return im.crop((cx-size//2,y0,cx+size//2,y0+size))

def make(build, view, s0=1.0):
    """build(scale)->Obj ; starts at s0 and auto-shrinks until the sprite fits 64x64"""
    s=s0
    for _ in range(4):
        obj=build(s); im=render(obj,view); out,f=fit64(im)
        if out is not None: return out
        s*=f*0.995
    return out
