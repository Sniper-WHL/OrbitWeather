package dev.orbitweather.coast;

import java.util.Arrays;
import static dev.orbitweather.coast.Pixels.*;

/**
 * Sea traffic at the scale of the original 480 x 216 artwork.
 * A reusable local pixel grid holds a single vessel, with the keel at y=0.
 * Using that grid for its reflection keeps the sail, pennant and cabin aligned.
 */
final class Harbor {
    private final Coast g;
    private static final int STRIDE=64, TALL=44;
    private final int[] boat=new int[STRIDE*TALL];
    private static final int LEFT=224, FLOOR=178;
    private final int[] waterline=new int[(FLOOR-117+1)*W];
    private final boolean[] foreground=new boolean[waterline.length];
    private int tick,wind=2,dir=-1,white,ivory,cool,red,accent,teal,wood,navy,glass,lamp,spray;
    private double lamps,rough;
    Harbor(Coast g){this.g=g;}
    void breeze(int level,int sign){
        wind=Math.max(0,Math.min(10,level));
        dir=sign<0?-1:1;
    }
    void beforePromenade(){
        System.arraycopy(g.pix,117*W,waterline,0,waterline.length);
    }
    void afterPromenade(){
        for(int i=0;i<foreground.length;i++)foreground[i]=waterline[i]!=g.pix[117*W+i];
        white=g.tone(0xfffef1,0xfff9dd,0xb8d8ed,0xd9e7e9);
        ivory=g.tone(0xffe8b6,0xffce86,0x89a3ce,0xacbbc9);
        cool=g.tone(0x91c5e2,0xd78b89,0x51669d,0x7593a9);
        red=g.tone(0xe54b39,0xda3e30,0xa24b64,0xc35248);
        accent=g.tone(0xff8a45,0xff8a40,0xef8050,0xeb8f61);
        teal=g.tone(0x137ea5,0x57558c,0x344780,0x397386);
        wood=g.tone(0x9d493b,0x923643,0x392447,0x713943);
        navy=g.tone(0x193456,0x412441,0x0e1634,0x162c46);
        glass=g.tone(0x33618f,0x6d4b7c,0x2d3456,0x335269);
        lamps=Math.max(g.night,Math.max((g.dusk-.60)*1.65,g.wet?.5:0));
        lamp=mix(0xffe08b,0xffb34c,lamps);
        spray=mix(g.foam,white,.38);
    }
    private void pt(int x,int y,int color){boat[(y<<6)+x+32]=color;}
    private void bar(int x,int y,int w,int color){
        int a=(y<<6)+x+32;
        if(w>0)Arrays.fill(boat,a,a+w,color);
    }
    private void pole(int x,int y,int to,int color){for(int j=y;j<=to;j++)pt(x,j,color);}
    private void clear(){Arrays.fill(boat,0);}
    private static int round(double v){return (int)Math.round(v);}
    private static double sat(double t){return Math.max(0,Math.min(1,t));}
    private double visibility(int x){return sat((x-LEFT)/18.);}
    // A broken upside-down image, sampled in moving ripples beneath the keel.
    private void stamp(int x,int y,int half,int height,int sign,double roll,double opacity){
        if(x+half<LEFT||x-half>=W||opacity<=0)return;
        for(int j=0;j<=height;j++){
            int a=(j<<6)+32, lean=round(roll*j);
            for(int i=-half;i<=half;i++){
                int color=boat[a+i];
                if(color==0)continue;
                int X=x+sign*i+lean;
                g.wash(X,y-j,color,opacity*visibility(X));
            }
        }
        int depth=Math.min(FLOOR-y,Math.min(13,4+height/3));
        for(int j=1;j<=depth;j++){
            int sample=(j-1)*height/Math.max(1,depth);
            int a=sample*STRIDE+32;
            int wave=round(Math.sin(j*1.9+tick*.24)*(1+j*.17+rough*.85));
            double light=opacity*(1-j/(double)(depth+1))*.57;
            for(int i=-half;i<=half;i++){
                int color=boat[a+i];
                if(color==0||hash((i+40)/3+tick/5,j)%6==0)continue;
                int X=x+wave+sign*i+round(roll*sample);
                g.wash(X,y+j,color,light*visibility(X));
            }
        }
    }
    private void ripple(int x,int y,int count,int color,double alpha){
        if(y<146||y>FLOOR)return;
        for(int i=0;i<count;i++)g.wash(x+i,y,color,alpha*visibility(x+i));
    }
    private void wake(int x,int y,int aft,int span,int sign,double power){
        for(int k=0;k<20;k++){
            int step=(tick/2+k*17)%37, offset=step*span/37;
            int X=x-sign*(aft+offset-4),Y=y+(k%2==0?1:-1)*(offset/10+hash(k,1)%2);
            int c=k%4==2?navy:spray;
            ripple(X,Y,1+hash(7,k)%5,c,(37-step)/37.*power);
        }
    }
    private void beacon(int x,int y,int color,double power){
        if(power<.04)return;
        for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++){
            int d=a*a+b*b;
            if(d<=5)g.wash(x+a,y+b,color,(d==0?1:d<=1?.38:.12)*power);
        }
        g.wash(x,y,0xfff6c5,power);
    }
    private void reflection(int x,int y,int color,int length,double power,int seed){
        for(int k=0;k<length && y+k<=FLOOR;k++){
            double a=Math.sin(k*2.4+seed+tick*.15);
            if(a<-.64)continue;
            int dx=round(a*(1+k*.075)+Math.cos(k+.11*tick+seed));
            ripple(x+dx,y+k,k%3==1?2:1,color,power*(1.-k/(double)length)*(.82+a*.17));
        }
    }

    private void mainSail(){
        // Moored between the two bridge towers with the bow swinging on the swell.
        int x=271+round(9*Math.sin(tick*.012)+5*Math.sin(tick*.0041));
        double t=tick*(.115+rough*.050);
        int y=165+round((.68+rough*.72)*Math.sin(t)+.32*Math.sin(t*.49));
        double roll=.030*Math.sin(t*.78)+.015*rough*Math.cos(t*1.57);
        boolean reef=g.wet||wind>=7;
        int h=reef?21:31;
        clear();
        pole(0,3,35,navy);
        for(int j=6;j<h;j++){
            double u=(h-j)/(double)(h-6);
            int w=1+round(13*Math.pow(u,.78)), a=-w-1;
            // The mainsail has a coral stripe, a lit leech and a curved foot.
            int c=j==h-9||j==h-10?red:j==h-11?accent:white;
            bar(a,j,w,c);
            pt(a,j,j>=h-11&&j<=h-9?wood:ivory);
            if(w>6){
                pt(-2,j,c==white?cool:wood);
                if(w>10)pt(-3,j,c==white?ivory:red);
            }
            if(j==10||j==15)bar(a+2,j,w-4,ivory);
            if(j==7)bar(a+1,j,w-2,accent);
        }
        // Jib on a separate stay; a sliver of sky between the two sails.
        for(int j=6;j<h-2;j++){
            double u=(h-2-j)/(double)(h-8);
            int a=2+round(3*u*u),b=2+round(14*u);
            bar(a,j,b-a+1,white);
            pt(a,j,cool);
            if(b-a>1)pt(b,j,ivory);
            if(j==8)bar(a+1,j,b-a,accent);
        }
        bar(-14,5,15,navy);bar(5,5,12,glass);
        if(reef)bar(-6,5,6,ivory);
        pole(-16,3,6,navy);pt(-16,6,red);
        bar(-10,4,8,white);bar(-11,3,12,navy);
        for(int j=-9;j<=-3;j+=3)bar(j,3,2,lamps>.32?lamp:teal);
        bar(-18,3,7,wood);bar(1,3,18,wood);
        bar(-18,2,37,white);bar(-16,1,33,red);bar(-14,0,29,navy);
        bar(-16,2,9,ivory);bar(-16,1,6,wood);
        for(int j=2;j<14;j+=4)bar(j,2,2,glass);
        pt(18,3,white);pt(19,3,ivory);
        int flick=(int)(Math.sin(tick*.47)*1.3);
        bar(-5,34,5,red);bar(-3,33,3,accent);bar(-7,34+flick,3,red);
        pt(0,35,lamps>.22?lamp:white);
        ripple(x-17,y+1,34,navy,.69);
        stamp(x,y,19,35,1,roll,1);
        for(int k=0;k<8;k++){
            int step=(tick/2+k*9)%19;
            int q=x+(k%2==0?-1:1)*(14+step/2);
            ripple(q,y+1+step/7,3+step%3,spray,.84-step*.04);
        }
        beacon(x+round(roll*35),y-35,0xffb441,lamps*(tick%37<5?.97:.48));
        beacon(x-9,y-3,lamp,lamps);
        reflection(x-8,y+2,lamp,10,lamps*.67,8);
    }

    private void dinghy(int color){
        int band=color==0?teal:accent;
        pole(0,1,17,navy);
        for(int j=3;j<16;j++){
            int n=1+(15-j)*6/12;
            bar(-n,j,n,j==8||j==9?band:white);
            pt(-n,j,j==8||j==9?navy:ivory);
            int k=1+(15-j)*6/12;
            if(k>1){bar(2,j,k-1,j==4?band:white);pt(k,j,cool);}
        }
        bar(-3,17,3,red);
        bar(-9,2,19,white);bar(-8,1,17,band);bar(-6,0,13,navy);
    }
    private void fishingBoat(){
        bar(-11,2,24,ivory);bar(-10,1,21,teal);bar(-8,0,17,navy);
        pole(3,3,11,navy);bar(1,11,3,red);pt(3,12,lamp);
        for(int j=0;j<8;j++)pt(4+j,10-j,glass);
        bar(-7,3,8,white);bar(-7,4,8,glass);bar(-7,5,8,ivory);bar(-8,6,10,accent);
        for(int j=-6;j<1;j+=3)bar(j,4,2,lamps>.23?lamp:cool);
        pole(-9,3,7,wood);bar(-11,7,3,red);
        bar(5,3,5,wood);pt(12,3,navy);
    }
    private void ferry(){
        bar(-15,2,33,white);bar(-14,1,30,teal);bar(-12,0,26,navy);
        bar(-12,3,25,white);bar(-11,4,23,glass);bar(-10,5,21,white);
        for(int j=-10;j<10;j+=3)bar(j,4,2,lamps>.1?lamp:cool);
        bar(-6,6,12,teal);bar(-5,7,11,white);bar(3,6,3,lamps>.25?lamp:navy);
        bar(-8,7,3,red);bar(-8,8,3,navy);pt(0,8,navy);pt(0,9,lamp);
    }
    private void freighter(){
        bar(-19,2,40,navy);bar(-18,1,37,navy);bar(-16,0,33,wood);
        bar(-16,3,6,white);bar(-16,4,6,glass);bar(-16,5,6,ivory);bar(-14,6,4,white);
        pt(-13,7,navy);pt(-13,8,lamp);
        for(int i=0;i<5;i++){
            int a=i*5-9;
            bar(a,3,4,(i&1)==0?red:teal);bar(a,4,4,(i&1)==0?accent:cool);
            if(i==1||i==2)bar(a,5,4,wood);
        }
        pt(19,3,white);
    }
    // Battened ochre sails of a traditional coastal junk, only in fair weather.
    private void junk(){
        bar(-12,0,25,navy);bar(-14,1,28,wood);bar(-13,2,28,ivory);
        bar(-14,3,6,red);bar(-13,4,5,navy);pt(14,3,wood);
        for(int n=0;n<2;n++){
            int x=n==0?-5:5,h=n==0?17:13;
            pole(x,3,h,navy);
            for(int j=4;j<h;j++){
                int w=3+(h-j)/4;
                int edge=x-w+2;
                bar(edge,j,w+2,(j-4)%3==0?wood:red);
                bar(edge,j,1,(j-4)%3==0?wood:accent);
                pt(x+2,j,wood);
                if(j<h-1)pt(x+3,j,accent);
            }
            pt(x+1,h,accent);bar(x-2,h,2,red);
        }
        pt(-11,3,lamp);pt(-9,3,lamp);
    }

    private void traffic(){
        // Ships leave the right edge or disappear into the haze at the bridge.
        int s=3;
        int unit=tick/s+142;
        int route=unit/345,slot=unit%345;
        int x=505-slot;
        if(x>=LEFT-21&&x<=501){
            int type=route%4;
            if(g.wet||wind>=7)type=3;
            int y=149+(type==3?0:1);
            clear();
            if(type==1)junk();else if(type==2)ferry();else freighter();
            double alpha=(g.kind==Coast.FOG?.36:g.wet?.56:.82);
            wake(x,y,18,24,-1,alpha*.62);
            stamp(x,y,21,17,-1,0,alpha);
            beacon(x+12,y-4,lamp,lamps*visibility(x)*.78);
        }
        int near=tick/2+225;
        int lap=near/306,step=near%306;
        int which=lap%6;
        int boatType=g.wet||wind>=7?2:which==0||which==3?0:which==2||which==5?1:2;
        if(boatType==2&&!g.wet&&wind<7&&((lap*306-225+153)*2/3+142)/345%4==2)boatType=1;
        // A second lane uses a different period. No simultaneous boats at the same berth.
        int sign=boatType==0?1:-1;
        int u=sign==1?206+step:505-step;
        if(u<LEFT-16||u>500||g.kind==Coast.STORM)return;
        int y=boatType==0?156:157;
        y+=round(.6*Math.sin(tick*.17));
        double opacity=g.kind==Coast.FOG?.51:.96;
        clear();
        if(boatType==0)dinghy((lap/3)%2);
        if(boatType==1)fishingBoat();
        if(boatType==2)ferry();
        wake(u,y,boatType==0?8:14,boatType==0?15:32,sign,.68);
        stamp(u,y,18,18,sign,.038*Math.sin(tick*.18),opacity);
        beacon(u,y-(boatType==0?17:6),lamp,lamps*visibility(u));
        reflection(u,y+2,lamp,8,lamps*.78,5);
    }
    private void buoy(){
        int x=407+round(Math.sin(tick*.027)),y=169+round((.80+rough*.35)*Math.sin(tick*.175));
        int lean=round((.65+rough*.4)*Math.sin(tick*.183));
        ripple(x-6,y+1,12,navy,.84);
        int t=(tick/3)%12;
        ripple(x-5-t/2,y+1+t/4,3,spray,.65-.045*t);
        ripple(x+4+t/2,y+1+t/4,4,spray,.76-.05*t);
        clear();
        bar(-3,0,7,navy);bar(-4,1,9,red);bar(-3,2,7,accent);
        bar(-2,3,5,white);bar(-1,4,3,red);bar(-1,5,3,red);bar(-1,6,3,white);
        pt(0,7,navy);pt(0,8,red);
        stamp(x,y,4,8,1,lean*.12,1.);
        double b=(tick%38<5||tick%38>=8&&tick%38<=10)?1.:.23;
        beacon(x+lean,y-8,0xff4b38,b*(.16+.84*lamps));
        reflection(x,y+2,0xff593c,7,lamps*b,4);
    }
    private void lights(){
        if(lamps>.02){
            for(int i=0;i<21;i++){
                int x=315+hash(i,14)%142;
                int color=i%4==0?0x75edff:i%4==1?0xfca7a0:lamp;
                double strength=lamps*(.48+.33*Math.sin(tick*.069+i*6.9));
                g.wash(x,143,color,lamps);
                reflection(x,146,color,6+hash(55,i)%14,strength,i);
            }
            for(int x=225;x<=311;x+=8)g.wash(x,136,lamp,lamps*.68);
            for(int x=240;x<310;x+=62){
                double b=tick%27<5?.95:.38;
                beacon(x,118,0xff524e,b*lamps);
                reflection(x,146,lamp,7,lamps*.52,x);
            }
        }
        for(int j=0;j<4;j++){
            int k=(j&1)==0?1:-1;
            int i=(tick/(j<2?2:3)+j*31)%130;
            int x=k==1?193+i:323-i;
            double a=visibility(x)*sat((318.-x)/12.);
            if(a<=0)continue;
            int y=135-j%2;
            g.wash(x,y,g.dark?lamp:ivory,a);
            g.wash(x-k,y,navy,.84*a);
            g.wash(x-2*k,y,g.dark?0xff7459:wood,a);
        }
    }
    private void surface(){
        int speed=(int)(tick*(1+rough*.60));
        for(int i=0;i<100;i++){
            int id=hash(i,131);
            int t=(speed+i*11)%43;
            int x=(hash(i,37)%W+dir*(speed/(3+id%5))%W+W)%W;
            int y=146+id%32;
            double a=Math.sin(t*(Math.PI/43))*(.11+rough*.16);
            int c=i%4==0?g.deep:spray;
            int n=1+hash(41,i)%6;
            for(int k=0;k<n&&x+k<W;k++)g.wash(x+k,y,c,a);
        }
        if(g.kind<=Coast.CLOUDS){
            for(int i=0;i<27;i++){
                int h=hash(441,i);
                int x=308+h%61-30, y=146+hash(96,i)%32;
                int a=(tick+i*27)%62;
                if(a<6){
                    double intensity=(6-a)/6.;
                    ripple(x,y,2,g.lit,intensity);
                    if(i%3==0&&a<3){
                        ripple(x+1,y-1,1,g.lit,.7);ripple(x+1,y+1,1,g.lit,.7);
                    }
                }
            }
        }
    }
    private void jump(int start,int y,int step,int side,int scale){
        if(step<0||step>23)return;
        int x=start+side*scale*step/2;
        if(step<12){
            double t=step/11.;
            int h=y-round((6+scale)*4*t*(1-t));
            int dy=step<4?1:step>7?-1:0;
            g.dot(x-side,h+dy,navy);g.dot(x,h,g.dark?0x61fff4:teal);g.dot(x+side,h-dy,navy);
            g.dot(x,h+1,spray);
            g.dot(x-2*side,h+dy*2-1,cool);g.dot(x-2*side,h+dy*2+1,glass);
        }
        int k=step>=11?step-11:step;
        int px=step>=11?start+side*scale*11/2:start;
        if(k<5){
            g.wash(px-k,y-4+k,spray,1.-k*.16);
            g.wash(px+k,y-5+k,spray,1.-k*.14);
        }
        if(k<11){
            ripple(px-k-2,y,3,spray,1.-k*.09);
            ripple(px+k-1,y,3,spray,1.-k*.09);
            ripple(px-k/2,y+1,2+k,spray,.84-k*.07);
        }
    }
    private void fish(){
        if(g.kind>Coast.GREY||wind>5)return;
        int slot=tick/362;
        int step=tick%362-76-hash(13,slot)%148;
        if(step<0||step>42)return;
        int x=324+hash(slot,63)%54;
        int d=slot%2==0?1:-1;
        jump(x,166,step,d,3);
        jump(x-8*d,169,step-6,d,2);
        if(slot%3==0)jump(x-14*d,165,step-13,d,3);
    }
    private final int[] taps={-1000,-1000,-1000}, tx=new int[3],ty=new int[3];
    private int finger;
    void splash(int x,int y,int frame){
        finger=(finger+1)%3;taps[finger]=frame;
        tx[finger]=Math.max(239,Math.min(460,x));ty[finger]=Math.max(155,Math.min(173,y));
    }
    private void touch(){
        int light=mix(0xfff6cc,0x74fcff,g.night);
        for(int n=0;n<taps.length;n++){
            int age=tick-taps[n];
            if(age<0||age>=31)continue;
            int x=tx[n],y=ty[n];
            for(int d=0;d<3;d++){
                int r=age-d*5;
                if(r<1||r>20)continue;
                double alpha=(1.-r/21.)*(1-d*.13);
                for(int dx=-r;dx<=r;dx++){
                    int dy=round(Math.sqrt(r*r-dx*dx)*.25);
                    if(hash(dx+29,d+3)%11==0)continue;
                    ripple(x+dx,y+dy,1,light,alpha);
                    ripple(x+dx,y-dy,1,light,alpha*.84);
                    ripple(x+dx,y+dy+1,1,navy,alpha*.52);
                }
            }
            int side=x>380?-1:1;
            if(!g.wet&&age<=23)jump(x,y,age,side,3);
            if(!g.wet&&age>4)jump(x-4*side,y+1,age-5,side,2);
            for(int i=0;i<8;i++){
                int t=age-i%3;
                if(t<0||t>=10)continue;
                int ox=x+round((i-3.5)*t*.39),oy=y-round((6+i%3*3)*t*(10.-t)*.04);
                g.wash(ox,oy,light,1.-t*.055);
                if(g.dark)beacon(ox,oy,0x35deff,.78-t*.057);
            }
        }
    }
    void render(int frame){
        tick=frame;
        rough=Math.min(1,.1*wind+(g.kind==Coast.STORM?.74:g.wet?.27:0));
        surface();
        lights();
        traffic();
        mainSail();
        buoy();
        fish();
        touch();
        // Foreground branches and grass occlude both vessels and their wakes.
        for(int y=119;y<=FLOOR;y++)for(int x=310;x<W;x++){
            if(foreground[(y-117)*W+x])g.pix[y*W+x]=g.back[y*W+x];
        }
    }
}
