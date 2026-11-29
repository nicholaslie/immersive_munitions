"""Real-world dimensions (mm) for each TACZ ammo id with a casing, scaled for a 64px sprite.
Lc=case length, OAL=loaded length, groove=(dia,width) or None (rimmed), ss/se=shoulder start/end from base,
end_d=body dia at shoulder start, neck_d=case mouth outer dia, bd=bullet dia, bl=bullet length, kind=nose shape."""
import math
import numpy as np
from engine import Obj, MATS

def S(Lc,OAL,rim_d,rim_h,groove,base_d,end_d,ss,se,neck_d,bd,bl,kind,tip=None):
    return dict(Lc=Lc,OAL=OAL,rim_d=rim_d,rim_h=rim_h,groove=groove,base_d=base_d,end_d=end_d,ss=ss,se=se,neck_d=neck_d,bd=bd,bl=bl,kind=kind,tip=tip)
CAL = {
 "22wmr":   S(26.8,34.4,7.6,1.0,None,6.9,6.7,26.8,26.8,6.6,5.7,14,"round"),
 "9mm":     S(19.15,29.7,9.96,1.2,(9.0,1.0),9.9,9.65,19.15,19.15,9.65,9.02,15,"round"),
 "45acp":   S(22.8,32.4,12.2,1.3,(11.0,1.1),12.1,11.9,22.8,22.8,11.9,11.5,16,"round"),
 "357mag":  S(33.0,40.4,11.2,1.6,None,9.6,9.4,33.0,33.0,9.4,9.1,17,"flat"),
 "50ae":    S(32.6,40.9,14.3,1.6,(13.0,1.3),13.9,13.5,32.6,32.6,13.5,12.7,18,"round"),
 "500mag":  S(41.3,54.0,14.6,1.8,None,13.3,13.1,41.3,41.3,13.1,12.7,24,"flat"),
 "45_70":   S(53.3,64.8,15.4,1.8,None,12.2,11.8,53.3,53.3,11.8,11.6,28,"flat"),
 "762x25":  S(24.9,34.9,9.9,1.0,(9.0,1.0),9.9,9.7,17.5,19.3,8.7,7.85,14,"spitzer"),
 "57x28":   S(28.9,40.5,7.95,1.0,(7.1,0.9),7.9,7.4,21.5,24.0,6.4,5.7,17,"spitzer"),
 "46x30":   S(30.0,38.5,8.0,1.0,(7.2,0.9),7.9,7.2,21.0,24.5,5.2,4.65,14,"spitzer"),
 "300blk":  S(34.7,57.4,9.6,1.2,(8.6,1.0),9.5,9.2,26.0,28.5,8.6,7.8,27,"spitzer"),
 "545x39":  S(39.5,57.0,11.3,1.4,(10.2,1.2),11.3,10.0,29.0,32.5,6.5,5.6,23,"spitzer"),
 "556x45":  S(44.7,57.4,9.6,1.3,(8.6,1.0),9.5,9.0,33.0,36.5,6.4,5.7,20,"spitzer"),
 "58x42":   S(42.0,58.0,10.9,1.3,(9.9,1.1),10.7,9.5,30.0,34.0,6.6,5.8,21,"spitzer"),
 "6x43":    S(43.0,61.0,11.3,1.4,(10.2,1.2),11.2,10.3,31.0,35.0,7.0,6.2,26,"spitzer"),
 "762x39":  S(38.7,55.9,11.35,1.5,(10.2,1.2),11.35,10.0,27.0,30.0,8.7,7.9,26,"spitzer"),
 "308":     S(51.2,69.9,12.0,1.3,(10.8,1.2),11.9,11.5,36.0,43.5,8.7,7.82,31,"spitzer"),
 "68x51fury":S(51.2,72.0,13.3,1.5,(12.0,1.2),13.0,11.9,34.0,41.0,9.0,7.0,30,"spitzer"),
 "792x57":  S(56.9,80.7,11.9,1.3,(10.7,1.2),11.9,11.2,41.0,48.0,9.0,8.2,33,"spitzer"),
 "30_06":   S(63.3,84.8,12.0,1.3,(10.8,1.2),11.9,11.2,47.0,53.5,8.7,7.82,31,"spitzer"),
 "762x54":  S(53.7,77.0,14.5,1.6,None,12.4,11.8,39.0,45.0,8.7,7.92,31,"spitzer"),
 "338":     S(69.2,93.5,14.9,1.6,(13.5,1.4),14.9,14.6,49.0,61.0,9.3,8.6,36,"spitzer"),
 "50bmg":   S(99.1,138.7,20.4,2.0,(18.5,1.6),20.4,18.0,71.0,86.0,14.6,12.9,55,"spitzer"),
 # Immersive Armorer gun pack (ammo ids in the immersive_armorer namespace)
 "454_casul": S(35.1,44.8,13.0,1.4,None,12.1,12.0,35.1,35.1,12.0,11.5,18,"flat"),          # .454 Casull, revolver
 "ap_ammo":   S(51.2,71.1,12.0,1.3,(10.8,1.2),11.9,11.5,36.0,43.5,8.7,7.82,32,"spitzer",tip=0.12),  # 7.62x51 AP, black tip
 "20mm":      S(60.0,64.0,26.0,2.0,(24.0,1.6),26.0,26.0,60.0,60.0,26.0,19.5,30,"flat"),   # 20mm cased telescoped: projectile sits inside
}
def hpx(oal): return 16+46*(oal/138.7)**0.65

def nose(kind,R,y0,y1,n=22):
    """points (y,r) for the exposed bullet from y0 (cylinder end) to y1 (tip)"""
    L=y1-y0; pts=[]
    if kind=="flat":
        cyl=0.6; yc=y0+L*cyl; pts=[(y0,R),(yc,R)]
        for i in range(1,5): t=i/4; pts.append((yc+(L*(1-cyl))*t*0.92, R*(1-0.42*t)))
        pts.append((y1-0.01,R*0.58)); pts.append((y1,R*0.5)); return pts
    cyl=0.30 if kind=="spitzer" else 0.32
    yc=y0+L*cyl; pts=[(y0,R),(yc,R)]; Ln=y1-yc
    for i in range(1,n+1):
        t=i/n
        if kind=="round": r=R*math.sqrt(max(1-t**2.1,0))
        else:                                              # tangent ogive (real spitzer profile)
            rho=(R*R+Ln*Ln)/(2*R); r=math.sqrt(max(rho*rho-(Ln*t)**2,0))+R-rho
        pts.append((yc+Ln*t, max(r,R*0.1)))
    return pts

def kscale(s):
    H=hpx(s['OAL']); ky=H/s['OAL']; kx=1.5*ky**0.6; return kx,ky

def case_pts(s,kx,ky):
    rr=lambda d:d*kx/2
    pts=[]; rim_h=max(s['rim_h']*ky,2.0); R0=rr(s['rim_d'])
    pts+=[(0,R0-0.9),(0.9,R0),(rim_h,R0)]; y=rim_h
    if s['groove']:
        gd,gh=s['groove']; gh=max(gh*ky,1.6)
        pts+=[(y+0.01,rr(gd)),(y+gh,rr(gd)),(y+gh+0.01,rr(s['base_d']))]; y+=gh
    else: pts+=[(y+0.01,rr(s['base_d']))]
    Lc=s['Lc']*ky
    ss=max(s['ss']/s['Lc']*Lc,y+1); se=max(s['se']/s['Lc']*Lc,ss+0.02)
    pts+=[(ss,rr(s['end_d'])),(se,rr(s['neck_d'])),(Lc,rr(s['neck_d']))]
    return pts,Lc

def build_casing(name):
    s=CAL[name]; kx,ky=kscale(s)
    def b(scale):
        pts,Lc=case_pts(s,kx,ky)
        return Obj(pts,[(0,Lc,'brass')],wall=max(1.3,0.7*kx),floor=2.4,scale=scale)
    return b

def build_round(name):
    s=CAL[name]; kx,ky=kscale(s)
    def b(scale):
        pts,Lc=case_pts(s,kx,ky); R=s['bd']*kx/2; OAL=s['OAL']*ky
        pts=pts+[(Lc+0.02,R)]+nose(s['kind'],R,Lc+0.02,OAL)
        zones=[(0,Lc,'brass'),(Lc+0.01,OAL+1,'copper')]
        if s['tip']: zones.append((OAL*(1-s['tip']),OAL+1,'steel'))
        return Obj(pts,zones,scale=scale)
    return b

def build_bullet(name):
    s=CAL[name]; bl=s['bl']; hb=22+34*(bl/58)**0.6; k=hb/bl     # uniform scale: true proportions, sized to fill the sprite
    def b(scale):
        R=s['bd']*k/2*(1.3 if s['kind']=='spitzer' else 1.0); exposed=(s['OAL']-s['Lc'])*k; Lb=hb     # rifle bullets drawn chunkier for icon readability
        yc0=Lb-exposed*1.0
        pts=[(0,R*0.80),(1.4,R*0.97),(2.6,R)]
        if s['kind']=="flat": pts+=nose("flat",R,2.6,Lb)[0:]
        else: pts+=nose(s['kind'],R,max(yc0,3.0),Lb)
        zones=[(0,Lb+1,'copper')]
        if s['tip']: zones.append((Lb*(1-s['tip']),Lb+1,'steel'))
        return Obj(pts,zones,scale=scale)
    return b

# ---------- 12 gauge: red plastic hull + brass head (uniform scale), and 40mm grenade ----------
def shotgun_obj(loaded,plastic='red',scale=1.0):
    k=0.88; rim_r=20.2*k/2; head_r=19.4*k/2; hull_r=18.4*k/2; head_h=16*k; H=70*k
    pts=[(0,rim_r-0.9),(0.9,rim_r),(2.0,rim_r),(2.01,head_r),(head_h-0.6,head_r),(head_h,hull_r+0.25),(head_h+0.8,hull_r),(H-1.6,hull_r)]
    if loaded: pts+=[(H-0.7,hull_r*0.93),(H,hull_r*0.80)]
    else: pts+=[(H,hull_r)]
    zones=[(0,head_h,'brass'),(head_h+0.01,H+1,plastic)]
    o=Obj(pts,zones,wall=0 if loaded else 1.5*0.9+0.2,floor=head_h*0.85,crimp=loaded,scale=scale)
    o.flutes=plastic; return o
def build_shell12(loaded,plastic='red'): return lambda scale:shotgun_obj(loaded,plastic,scale)

def grenade_obj(kind,scale=1.0):
    k=0.60; rim_r=41*k/2; body_r=39.5*k/2; Lc=46*k; OAL=99*k
    case=[(0,rim_r-0.9),(0.9,rim_r),(max(3*k,2.0),rim_r),(max(3*k,2.0)+0.01,body_r),(Lc-0.01,body_r),(Lc,body_r*0.97)]
    R=38.0*k/2; cap=Lc+0.02; band_a=cap+3*k; band_b=cap+9*k
    proj=[(cap,R),(band_a,R),(band_a+0.01,R*1.0),(band_b,R*1.0)]
    # round ogive nose
    y0=band_b; L=OAL-y0
    for i in range(1,18):
        t=i/17; proj.append((y0+L*t,max(R*math.sqrt(max(1-t**2.0,0)),R*0.16)))
    if kind=="case":
        return Obj(case,[(0,Lc,'brass')],wall=1.8,floor=3,scale=scale)
    if kind=="round":
        return Obj(case+proj,[(0,Lc,'brass'),(Lc+0.01,band_a,'olive'),(band_a,band_b,'copper'),(band_b,OAL+1,'olive')],scale=scale)
    # projectile alone, scaled up to fill the sprite
    kk=1.45
    pts=[(0,R*kk*0.86),(2,R*kk)]+[((y-cap)*kk+2,r*kk) for y,r in proj[1:]]
    return Obj(pts,[(0,(band_b-cap)*kk+2,'copper'),((band_a-cap)*kk+2,(band_b-cap)*kk+2,'copper'),((band_b-cap)*kk+2.01,OAL*2,'olive'),(0,(band_a-cap)*kk+2,'olive')],scale=scale)
def build_grenade(kind): return lambda scale:grenade_obj(kind,scale)

def slug_obj(scale=1.0):
    k=1.7; R=18.0*k/2*0.62; L=46
    pts=[(0,R*0.8),(1.2,R*0.96),(2.2,R)]
    for i,y in enumerate((6,11,16)): pts+=[(y,R),(y+0.5,R*0.9),(y+1.6,R*0.9),(y+2.1,R)]
    y0=21
    for i in range(1,16):
        t=i/15; pts.append((y0+(L-y0)*t,max(R*math.sqrt(max(1-t**2.0,0)),R*0.18)))
    return Obj(pts,[(0,L+1,'grey')],scale=scale)

# ---------- matched sets: casing, projectile and round share one profile, scale and frame ----------
# The case mouth is exactly the projectile's width with a WALL px rim, so a projectile set in the mouth fills its
# shaded entrance. The projectile includes its shank (the part hidden in the case), SHANK=False draws only what
# shows on the round. 'seated' is the projectile resting in the mouth, before the press pushes it down (preview).
WALL = 1.0

def cartridge_set(name, shank=True):
    s=CAL[name]; kx,ky=kscale(s)
    def b(scale):
        pts,Lc=case_pts(s,kx,ky); OAL=s['OAL']*ky
        neck=pts[-1][1]
        R=min(s['bd']*kx/2, neck-WALL)                     # bullet: the mouth's width, inside a WALL px rim
        nose_pts=nose(s['kind'],R,Lc+0.02,OAL)
        tipz=[(OAL*(1-s['tip']),OAL+1,'steel')] if s['tip'] else []
        sh=max(s['bl']-(s['OAL']-s['Lc']),0)*ky if shank else 0.0
        def proj(base):                                     # bullet from base up, same nose as the round's
            body=[(base,R*0.86),(base+0.8,R)] if base<Lc-0.5 else [(base,R)]
            return body+[p for p in nose_pts if p[0]>base+0.8]
        rnd=Obj(pts+[(Lc+0.02,R)]+nose_pts,[(0,Lc,'brass'),(Lc+0.01,OAL+1,'copper')]+tipz,scale=scale,center=OAL)
        cas=Obj(pts,[(0,Lc,'brass')],wall=neck-R,floor=2.4,scale=scale,center=OAL)
        pz=[(0,OAL+sh+1,'copper')]+[(a+0,b,m) for a,b,m in tipz]
        prj=Obj(proj(Lc-sh),pz,scale=scale,center=OAL)
        seat=Obj([(y+sh,r) for y,r in proj(Lc-sh)],[(0,OAL+sh+1,'copper')]+[(a+sh,b+sh,m) for a,b,m in tipz],scale=scale,center=OAL)
        return {'round':rnd,'casing':cas,'projectile':prj,'seated':seat}
    return b

def grenade_set(shank=True, warhead='olive'):
    """40mm: aluminium case, olive grenade (or `warhead`) with a copper driving band. Its base sits SH px inside
    the case."""
    k=0.60; rim_r=41*k/2; body_r=39.5*k/2; Lc=46*k; OAL=99*k; R=body_r-WALL
    case=[(0,rim_r-0.9),(0.9,rim_r),(max(3*k,2.0),rim_r),(max(3*k,2.0)+0.01,body_r),(Lc,body_r)]
    band_a=Lc+3*k; band_b=Lc+9*k; sh=12*k if shank else 0.0
    def proj(base):
        pts=[(base,R*0.9),(base+0.8,R),(band_b,R)]
        for i in range(1,18):
            t=i/17; pts.append((band_b+(OAL-band_b)*t,max(R*math.sqrt(max(1-t**2.0,0)),R*0.16)))
        return pts
    def zones(d=0): return [(0,band_a+d,warhead),(band_a+d,band_b+d,'copper'),(band_b+d,OAL+d+1,warhead)]
    def b(scale):
        rnd=Obj(case+[(Lc+0.02,R)]+proj(Lc+0.02)[2:],[(0,Lc+0.01,'alu')]+[(max(a,Lc+0.01),bb,m) for a,bb,m in zones()],scale=scale,center=OAL)
        cas=Obj(case,[(0,Lc,'alu')],wall=WALL,floor=3,scale=scale,center=OAL)
        prj=Obj(proj(Lc-sh),zones(),scale=scale,center=OAL)
        seat=Obj([(y+sh,r) for y,r in proj(Lc-sh)],zones(sh),scale=scale,center=OAL)
        return {'round':rnd,'casing':cas,'projectile':prj,'seated':seat}
    return b

class ShotColumn:
    """The 12 gauge's projectile, exactly the hull's inner width R, lead pellets in layers of three (pre-scale px).
    style: 'petal'  white shot cup with four slits down its sides showing the lead, pellets level with the rim
           'stack'  a short white wad at the bottom with bare buckshot stacked above it
           'heap'   a red cup matching the hull, pellets heaped above the rim in a mound
           'slug'   a white wad at the bottom and a ribbed lead Foster slug above it, its domed top level with the rim
           'darts'  a white wad at the bottom and a bundle of pointed steel flechettes standing on it
    shot: the pellets' ramp (lead; Zero Contact's dragon's breath fills the cup with something else)"""
    def __init__(self, base, R, height, center, scale=1.0, style='petal', cup_wall=0.8, pellet_r=2.6, wad=6.0, shot='lead'):
        s=scale; self.C=center*s; self.wall=0.0; self.crimp=False; self.style=style; self.shot=shot
        self.base=base*s; self.R=R*s; self.top=(base+height)*s; self.H=self.top; self.cw=cup_wall*s
        self.wad=self.base+wad*s; self.cupmat='red' if style=='heap' else 'plastic'
        r=pellet_r*s; self.pr=r
        ring=(R*s-r-0.1*s) if style=='stack' else (R*s-self.cw-r-0.1*s)
        floor=self.wad if style=='stack' else self.base+self.cw
        y={'petal':self.top-0.9*r,'stack':self.top-r,'heap':self.top+0.35*r}.get(style,self.top)
        self.pellets=[(0.0,self.top+1.05*r,0.0)] if style=='heap' else []   # the mound's crown
        self.darts=[]
        if style=='darts':                                 # a centre dart and a ring of six (x, z, radius)
            dr=0.75*s; ring=R*s-dr-0.25*s
            self.darts=[(0.0,0.0,dr)]+[(ring*math.cos(math.radians(30+60*i)),ring*math.sin(math.radians(30+60*i)),dr) for i in range(6)]
            self.pellets=[]; return
        if style=='slug': return
        k=0
        while y-r>floor-0.3*r:                             # layers from the top down, each turned 60 degrees
            for i in range(3):
                a=math.radians(90+120*i+60*(k%2))
                self.pellets.append((ring*math.cos(a),y,ring*math.sin(a)))
            y-=1.55*r; k+=1
    def _cup(self,X,Yo,Z):
        rho=np.hypot(X,Z)
        if self.style in ('stack','slug','darts'):                            # the wad: a solid disc
            return np.maximum(np.maximum(rho-self.R,self.base-Yo),Yo-self.wad)
        outer=np.maximum(np.maximum(rho-self.R,self.base-Yo),Yo-self.top)
        inner=np.maximum(rho-(self.R-self.cw),self.base+self.cw-Yo)
        d=np.maximum(outer,-inner)
        if self.style=='petal':                            # four slits from near the bottom to the rim
            a=np.mod(np.arctan2(Z,X)-math.pi/4,math.pi/2)-math.pi/4
            slit=np.maximum(np.abs(a)*rho-0.75*self.cw*1.6,self.base+0.3*(self.top-self.base)-Yo)
            d=np.maximum(d,-slit)
        return d
    def _shot(self,X,Yo,Z):
        if self.style=='slug':                             # domed cylinder with eight shallow ribs' grooves
            rho=np.hypot(X,Z); dome=0.45*self.R; yd=self.top-dome
            rs=np.where(Yo<yd,self.R,self.R*np.sqrt(np.clip(1-((Yo-yd)/dome)**2,0,1)))
            a=np.mod(np.arctan2(Z,X),math.pi/4)-math.pi/8
            groove=(np.abs(a)<0.09)&(Yo<yd)&(Yo>self.wad+0.8*self.pr)
            return np.maximum.reduce([rho-rs+np.where(groove,0.45*self.pr,0.0),self.wad-Yo,Yo-self.top])
        if self.style=='darts':                            # thin rods, pointed over their top quarter
            d=np.full(np.shape(X),1e9); tip=0.28*(self.top-self.wad); yt=self.top-tip
            for px,pz,dr in self.darts:
                r=np.where(Yo<yt,dr,dr*np.clip((self.top-Yo)/tip,0,1))
                d=np.minimum(d,np.maximum.reduce([np.hypot(X-px,Z-pz)-r,self.wad-Yo,Yo-self.top]))
            return d
        d=np.full(np.shape(X),1e9)
        for px,py,pz in self.pellets: d=np.minimum(d,np.sqrt((X-px)**2+(Yo-py)**2+(Z-pz)**2)-self.pr)
        return d
    def sdf(self,X,Y,Z):
        Yo=Y+self.C/2
        return np.minimum(self._cup(X,Yo,Z),self._shot(X,Yo,Z))
    def mat_xyz(self,X,Y,Z):
        Yo=Y+self.C/2
        lead=self._shot(X,Yo,Z)<self._cup(X,Yo,Z)+0.05
        return np.where(lead,MATS.index(self.shot),MATS.index(self.cupmat))

def shell_set(plastic='red', style='petal', shot='lead'):
    """12 gauge: crimped round, open hull, and the shot column (the hull's inner width): under the crimp in the
    round, resting in the hull's mouth when seated."""
    k=0.88; H=70*k; hull_r=18.4*k/2; wall=1.5*0.9+0.2; col=22.0
    def b(scale):
        rnd=shotgun_obj(True,plastic,scale); cas=shotgun_obj(False,plastic,scale)
        rnd.C=cas.C=rnd.H
        base=H-1.6-col
        prj=ShotColumn(base,hull_r-wall,col,H,scale,style,shot=shot)
        seat=ShotColumn(H,hull_r-wall,col,H,scale,style,shot=shot)
        return {'round':rnd,'casing':cas,'projectile':prj,'seated':seat}
    return b

def twenty_set(shank=True):
    """20mm (Immersive Armorer's cannon round), drawn as a conventional 20x102: a long bottlenecked brass case and an
    olive HE shell with a copper driving band and a yellow ring. True proportions (no small-calibre width boost)."""
    oal=166.0; ky=hpx(oal)/oal; kx=ky*1.15
    X=lambda d:d*kx/2; Y=lambda y:y*ky
    Lc=Y(102); OAL=Y(oal)
    case=[(0,X(29.9)-0.9),(0.9,X(29.9)),(Y(2.5),X(29.9)),(Y(2.5)+0.01,X(25.5)),(Y(5),X(25.5)),
          (Y(5)+0.01,X(29.6)),(Y(80),X(28.6)),(Y(86),X(21.8)),(Lc,X(21.8))]
    R=min(X(20),X(21.8)-WALL); yb=OAL-Y(75); sh=(Lc-yb) if shank else 0.0
    if not shank: yb=Lc
    proj=[(yb,R*0.9),(yb+0.8,R),(Y(124),R)]+[p for p in nose('spitzer',R,Y(124),OAL) if p[0]>Y(124)+0.01]
    pz=[(0,OAL+1,'olive'),(Y(103),Y(108),'copper'),(Y(118),Y(122),'brass')]
    def b(scale):
        rz=[(0,Lc,'brass')]+[(max(a,Lc+0.01),bb,m) for a,bb,m in pz]
        return {'round':Obj(case+[(Lc+0.02,R)]+[p for p in proj if p[0]>Lc+0.05],rz,scale=scale,center=OAL),
                'casing':Obj(case,[(0,Lc,'brass')],wall=X(21.8)-R,floor=3,scale=scale,center=OAL),
                'projectile':Obj(proj,pz,scale=scale,center=OAL),
                'seated':Obj([(y+sh,r) for y,r in proj],[(a+sh,bb+sh,m) for a,bb,m in pz],scale=scale,center=OAL)}
    return b

# ---------- RPG-7 round: a body of revolution plus fins ----------
class Rocket:
    """A body of revolution (pts, zones) plus four fins: thin plates at 45 degrees, from radius r_in out to
    r_out(y) between heights y0..y1, coloured fin_mat. Radii are drawn `wide` times true so the long, thin round
    reads in an inventory slot."""
    def __init__(self, pts, zones, fins, scale=1.0, fin_mat='grey', fin_t=0.8, wide=1.8, wall=0.0, floor=3.0, center=None):
        pts=[(y,r*wide) for y,r in pts]
        fins=[(y0,y1,r_in*wide,(lambda f:lambda y:f(y)*wide)(r_out)) for y0,y1,r_in,r_out in fins]
        self.body=Obj(pts,zones,wall=wall*wide,floor=floor,scale=scale,center=center)   # wall: an open tube (its bore)
        self.s=scale; self.fins=fins; self.fin_mat=fin_mat; self.t=fin_t*scale
        self.base,self.H=self.body.base,self.body.H
        self.C=self.body.C; self.wall=self.body.wall; self.floor=self.body.floor; self.crimp=False
    def r_out(self,Yo): return self.body.r_out(Yo)
    def _fins(self,X,Yo,Z):
        d=np.full(np.shape(X),1e9)
        for y0,y1,r_in,r_out in self.fins:
            y0,y1,r_in=y0*self.s,y1*self.s,r_in*self.s
            ro=r_out(Yo/self.s)*self.s
            for a in (math.pi/4,3*math.pi/4,5*math.pi/4,7*math.pi/4):
                u=X*math.cos(a)+Z*math.sin(a); v=-X*math.sin(a)+Z*math.cos(a)
                d=np.minimum(d,np.maximum.reduce([np.abs(v)-self.t,r_in-u,u-ro,y0-Yo,Yo-y1]))
        return d
    def sdf(self,X,Y,Z):
        Yo=Y+self.C/2
        return np.minimum(self.body.sdf(X,Yo-self.body.C/2,Z),self._fins(X,Yo,Z))
    def mat_xyz(self,X,Y,Z):
        Yo=Y+self.C/2
        fin=self._fins(X,Yo,Z)<self.body.sdf(X,Yo-self.body.C/2,Z)
        return np.where(fin,MATS.index(self.fin_mat),self.body.mat_at(Yo))

def rpg_rocket(scale):
    """The PG-7V as it's loaded: khaki paper booster at the back with the fins folded flat along it, a nozzle ring,
    the grey sustainer motor, a brass band, the olive warhead (short cylinder, long cone) and the fuze tip."""
    pts=[(0,3.8),(0.8,4.2),(30,4.2),(30.01,3.0),(32,3.0),(32.01,2.6),(52,2.6)]
    y=52; R=4.25; top=y+34
    pts+=[(y+0.01,3.6),(y+2,3.6),(y+2.01,R),(y+12,R)]+[(y+12+22*i/8,R+(1.2-R)*i/8) for i in range(1,9)]
    pts+=[(top+0.01,1.0),(top+5,0.7),(top+5.6,0.35)]
    zones=[(0,30,'khaki'),(30,32,'steel'),(32,y,'grey'),(y,y+2,'brass'),(y+2,top,'olive'),(top,top+6,'steel')]
    folded=[(4,27,4.0,lambda yy:np.full(np.shape(yy),4.75))]
    return Rocket(pts,zones,folded,scale)

def rpg_set(shank=True):
    """The RPG-7 round built like a cartridge, on the round's frame: the booster tube is its 'casing' (khaki paper,
    fins folded, open at the top, its bore exactly the rocket's nozzle), the rocket its 'projectile' (nozzle, motor,
    brass band, warhead, fuze), and the round is the loaded PG-7V (rpg_rocket). Seated, the rocket rests with its
    nozzle in the booster's mouth; the press pushes it down by the nozzle's length."""
    nozzle=3.0; y=52; R=4.25; top=y+34; OAL=top+5.6
    warhead=[(y+0.01,3.6),(y+2,3.6),(y+2.01,R),(y+12,R)]+[(y+12+22*i/8,R+(1.2-R)*i/8) for i in range(1,9)] \
            +[(top+0.01,1.0),(top+5,0.7),(top+5.6,0.35)]
    wz=[(y,y+2,'brass'),(y+2,top,'olive'),(top,top+6,'steel')]
    base=26.0 if shank else 30.0; sh=30.0-base
    def rocket(d):
        pts=[(base+d,nozzle*0.9),(base+d+0.8,nozzle),(32+d,nozzle),(32.01+d,2.6),(52+d,2.6)]+[(yy+d,r) for yy,r in warhead]
        return pts,[(0,32+d,'steel'),(32+d,y+d,'grey')]+[(a+d,b+d,m) for a,b,m in wz]
    folded=[(4,27,4.0,lambda yy:np.full(np.shape(yy),4.75))]
    def b(scale):
        rnd=rpg_rocket(scale); rnd.C=rnd.body.C=OAL*scale
        cas=Rocket([(0,3.8),(0.8,4.2),(30,4.2)],[(0,31,'khaki')],folded,scale,wall=4.2-nozzle,center=OAL)
        cas.C=OAL*scale
        rp,rz=rocket(0); prj=Rocket(rp,rz,[],scale,center=OAL); prj.C=OAL*scale
        sp,sz=rocket(sh); seat=Rocket(sp,sz,[],scale,center=OAL); seat.C=OAL*scale
        return {'round':rnd,'casing':cas,'projectile':prj,'seated':seat}
    return b

def empty_fuel_canister(scale):
    """The chemical's aluminium canister, empty: no fuel band (the Bottling Machine fills it)."""
    return Obj([(0,8.4),(1,9),(30,9),(33,4.5),(33.01,3.6),(38,3.6)],[(0,33,'alu'),(33,39,'steel')],scale=scale)

# ---------- Immersive Armorer's other ammo: cut steel rod, three capacitor cells, flammable chemical ----------
def armorer_items():
    """{ammo id: build(scale)->Obj}, in an industrial IE style: a steel bar with chamfered cut ends; capacitor cells
    as aluminium cans with two coloured bands (red burst, blue stream, orange high power), copper end caps and a
    brass terminal; the chemical as an aluminium canister with a brown band (the fuel) and a dark screw cap. Drawn
    as icons (they have no casing or projectile)."""
    rod=([(0,2.4),(1,3.2),(45,3.2),(46,2.4)],[(0,47,'grey')])
    def cell(c):
        pts=[(0,6.8),(0.6,7.2),(3,7.2),(3.01,6.6),(37,6.6),(37.01,7.2),(39.4,7.2),(40,6.8),(40.01,2.5),(43,2.5)]
        return pts,[(0,3,'copper'),(3,37,'alu'),(9,13,c),(27,31,c),(37,40,'copper'),(40,44,'brass')]
    chem=([(0,8.4),(1,9),(30,9),(33,4.5),(33.01,3.6),(38,3.6)],[(0,33,'alu'),(11,23,'brown'),(33,39,'steel')])
    items={'cut_steel_rod':rod,'burst_capacitor':cell('red'),'stream_capacitor':cell('blue'),
           'high_power_capacitor':cell('orange'),'chemical':chem}
    return {k:(lambda pz:lambda s:Obj(pz[0],pz[1],scale=s))(v) for k,v in items.items()}
