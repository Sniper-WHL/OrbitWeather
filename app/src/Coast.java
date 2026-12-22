package dev.orbitweather.coast;

import java.util.Arrays;

/** Hand drawn pixel panorama. Sunset, moonlight and precipitation share one continuous coastline. */
final class Coast extends Pixels {
    static final int CLEAR=0,CLOUDS=1,GREY=2,FOG=3,RAIN=4,STORM=5,SNOW=6;
    final int[] back=new int[W*H];
    final Harbor harbor=new Harbor(this);
    int sx=306,sy=65,kind;
    double dusk,night,gloom;
    boolean dark,wet;
    int top,mid,low,haze,sea,sea2,lit,sun,trim,shade,deep,foam;
    final int[] cloud=new int[6];
    int tone(int day,int gold,int midnight,int rain){
        return mix(mix(mix(day,gold,dusk),rain,gloom),midnight,night);
    }
    void paint(int type,double gold,double moon,int altitude){
        dusk=gold;night=moon;kind=type;
        dark=moon>.54; wet=type==RAIN||type==STORM;
        gloom=type==STORM?1:type==RAIN?.88:type==FOG?.67:type==SNOW?.61:type==GREY?.60:type==CLOUDS?.13:0;
        sy=altitude; sx=307;
        rand.setSeed(5548);
        top=tone(0x2859af,0x413979,0x0a1034,0x283754);
        mid=tone(0x44aceb,0xe57089,0x233873,0x5a7591);
        low=tone(0xa2e6fc,0xffb16e,0x584882,0x8aa3b7);
        haze=tone(0xfff3c7,0xffdb91,0xbb688f,0xcbdad4);
        sea=tone(0x52c1db,0xf08187,0x414281,0x759ba5);
        sea2=tone(0x18599c,0x633f82,0x192451,0x274768);
        lit=tone(0xfffac9,0xffdb88,0xffc575,0xffdf8c);
        sun=tone(0xfff9bd,0xfff4aa,0xfff1c1,0xe2edf1);
        trim=tone(0x545c85,0x874f72,0x34305d,0x39536a);
        shade=tone(0x273c68,0x482f52,0x191736,0x233449);
        deep=tone(0x13264d,0x2b2040,0x0d102b,0x132537);
        foam=tone(0xc4fff9,0xffbf91,0x9a98c3,0xc6ebee);
        cloud[0]=tone(0x8eabe2,0x895487,0x282854,0x465770);
        cloud[1]=tone(0xa4c5f1,0xbe6687,0x313568,0x536980);
        cloud[2]=tone(0xc1dcff,0xeb8591,0x414579,0x6e8395);
        cloud[3]=tone(0xdeedff,0xffa487,0x65548c,0x8ba2b6);
        cloud[4]=tone(0xfff9e9,0xffcf8a,0x9671a0,0xb5c3cb);
        cloud[5]=tone(0xfffced,0xffe6a5,0xaf83a8,0xcdd9dd);
        sky();
        shore();
        water();
        if(kind==FOG)for(int y=28;y<177;y++)for(int x=0;x<W;x++)
            wash(x,y,dark?0x8289aa:0xe2eef4, .6*Math.max(0,1-Math.abs(130-y)/90.));
        harbor.beforePromenade();
        palm();
        ledge();
        harbor.afterPromenade();
        System.arraycopy(pix,0,back,0,pix.length);
    }

    private void sky(){
        int light=dark?0xc7d5ff:0xffeb89;
        for(int y=0;y<150;y++){
            int b=y<80?mix(top,mid,y/80.):y<116?mix(mid,low,(y-80)/36.):mix(low,haze,(y-116)/32.);
            for(int x=0;x<W;x++){
                double dx=x-sx,dy=y-sy,d=Math.sqrt(dx*dx+dy*dy);
                double bloom=(kind>=GREY?.06:dark?.28:.42+.20*dusk)*Math.pow(Math.max(0,1-d/(dark?63:89)),2.);
                int z=mix(b,light,bloom);
                dot(x,y,mix(z,shade,Math.max(0,1.-x/291.)*(dark?.1:.255)));
            }
        }
        if(night>.14 && kind<=CLOUDS){
            for(int i=0;i<248;i++){
                int x=r(W),y=r(118);int c=mix(pix[y*W+x],r(5)==0?0xffc690:0xc0deff,night*(.19+r(75)/100.));
                if(i%29==0)spark(x,y,1,c);else dot(x,y,c);
            }
        }
        if(kind<=CLOUDS){
            int rad=dark?15:17;
            for(int y=-rad-7;y<=rad+7;y++)for(int x=-rad-7;x<=rad+7;x++){
                double d=Math.sqrt(x*x+y*y);
                if(d<=rad+.3 && (!dark||Math.pow(x-6,2)+Math.pow(y+6,2)>rad*rad-23)){
                    int z=mix(0xfffee2,sun,(y+rad)/(rad*2.));
                    if(!dark&&y>9&&dusk>.7&&(y==13||y==16))continue;
                    dot(sx+x,sy+y,z);
                }else if(d>rad&&d<rad+6)wash(sx+x,sy+y,light,d<rad+3?.18:.08);
            }
        }
        // Thin horizontal streamers, separated at the centre to leave the sun visible.
        for(int i=0;i<32;i++){
            int x=range(201,475),y=range(70,129),n=range(7,41);
            if(Math.abs(y-sy)<15&&Math.abs(x-sx)<31)continue;
            int c=mix(pix[x+y*W],cloud[4],.24+r(35)/100.);
            stripe(x,y,n,c);stripe(x+3+r(6),y-1,n/2,c);stripe(x-6,y+1,n/3,c);
        }
        if(kind>=GREY){
            for(int i=0;i<25;i++){
                int x=r(W+80)-40, y=r(57)-10;
                bank(x,y,range(29,63),.79,true);
            }
            for(int i=0;i<10;i++)bank(220+r(260),range(32,82),range(15,38),.66,true);
        }else if(kind==CLOUDS){
            bank(259,26,22,.68,false);bank(217,20,14,.75,false);
            bank(285,35,13,.51,false);
            bank(93,4,29,.58,false);bank(133,10,11,.61,false);
            bank(364,62,37,1.15,false);
        }
        boolean muted=kind>=GREY;
        // Cumulus towers. Each billow has its own stepped, sun-facing rim.
        if(!dark||kind!=CLEAR){
            bank(459,85,76,1.07,muted);
            bank(405,90,51,1.27,muted);
            bank(380,95,38,.91,muted);
            bank(358,96,18,.85,muted);
            bank(451,108,37,.91,muted);
            bank(329,116,25,.59,muted);
            bank(342,109,11,.67,muted);
            bank(259,104,21,.73,muted);
            bank(234,108,13,.54,muted);
            bank(-3,107,29,.85,muted);
            bank(26,116,19,.58,muted);
        }else{
            bank(444,105,49,.60,false);bank(378,108,24,.48,false);
        }
        for(int i=0;i<11;i++)bank(r(494),range(120,139),range(9,29),.42,muted);
    }
    void bank(int cx,int base,int size,double ratio,boolean muted){
        int first=cx-size,last=cx+size;
        int off=muted?1:0;
        // Groups of overlapping pixel clusters share one light direction.
        int start=range(-size/3,size/3),h=(int)(size*ratio*.78);
        for(int layer=0;layer<3;layer++){
            int n=layer==0?9:14;
            for(int i=0;i<n;i++){
                double u=(double)i/(n-1);
                int x=(int)(first+(last-first)*u)+range(-2,2);
                double amp=Math.max(0,1.-Math.abs(x-cx-start)/(double)size)*.5+.34*Math.sin(u*Math.PI);
                int w=Math.max(2,(int)((.09+r(25)/110.)*size*(.42+amp)));
                int high=Math.max(2,(int)(w*ratio*.93));
                int y=(int)(base-amp*h*(.87-layer*.32))-r(Math.max(1,h/10+1));
                int c=Math.max(1,5-layer-off);
                int cut=layer==2?r(3):r(2);
                oval(x,y,w,high,cloud[c]);
                oval(x+(w>3?1:0),y+Math.max(1,high/5),w,high,cloud[Math.max(1,c-1-cut)]);
                if(layer==0&&w>=6)oval(x-w/2,y-high/2,w/2,high/2,cloud[c]);
                box(x-w,y,w*2+1,Math.max(0,base-y),cloud[Math.max(0,c-2)]);
                if(layer==2&&w>2)stripe(x-w-2,y+1,w*2+4,cloud[Math.max(1,c-1)]);
            }
        }
        for(int j=0;j<11;j++){
            int x=range(first,last),y=base+r(5)-2;int n=range(3,Math.max(5,size/2));
            stripe(x,y,n,cloud[r(3)]);
        }
    }
    void shore(){
        // Three layers of hazy coastal islands.
        for(int i=0;i<3;i++){
            int c=mix(mix(haze,mid,.43),trim,.39+.185*i);
            for(int x=0;x<W;x++){
                double w=3*Math.sin(x*.052+i*1.1)+2*Math.cos(x*.13+i)+Math.sin(x*.34+i);
                double p=Math.max(0,(x-275.)/189.);
                int y=(int)(130+5*i+w*(1.-i*.15)+r(2)-p*16-6*Math.cos(.028*x+i)*Math.pow(p,.4));
                box(x,y,1,Math.max(0,146-y),c);
            }
        }
        // A distant sea crossing with two cable fans.
        int bridge=mix(trim,haze,.27);
        for(int x=100;x<350;x+=12)box(x,137,2,9,bridge);
        for(int x=240;x<313;x+=62){
            for(int a=-26;a<=26;a+=5)line(x,121,x+a,136,mix(haze,trim,.39));
            box(x-1,119,2,25,bridge);stripe(x-2,122,4,bridge);
            dot(x,118,dark?0xff7759:lit);
        }
        stripe(100,136,251,bridge);stripe(110,137,235,bridge);
        for(int i=0;i<73;i++){
            int x=range(391,481),h=range(4,22)+Math.max(0,(x-393)/6),w=range(3,11);
            int c=mix(trim,haze,r(42)/100.);
            box(x,144-h,w,h,c);
            box(x,144-h,2,h,mix(c,lit,.22));
            if(i%3==0)box(x+2,142-h,w-3,2,c);
            for(int y=146-h;y<142;y+=3)for(int j=x+1;j<x+w-1;j+=3)
                if(r(4)==0)dot(j,y,dark?lit:mix(c,0xffffff,.41));
        }
        // Zhuhai Opera House: two illuminated fan shells above the waterfront.
        shell(372,141,40,43);shell(337,141,25,28);
        for(int i=0;i<120;i++){
            int x=range(298,484);
            int h=r(3)+(x-312)/68;
            oval(x,144-h,r(5)+1,h+1,mix(shade,trim,.12+r(60)/100.));
        }
        box(317,143,166,3,shade);
        for(int i=0;i<53;i++)stripe(range(315,479),143,1+r(3),r(2)==0?lit:cloud[4]);
    }
    void shell(int x,int y,int w,int h){
        int edge=tone(0xfffcdf,0xffeeac,0x9ce6fd,0xe2ecf0);
        int shadow=tone(0x698cd0,0xbc6284,0x6154b1,0x63849b);
        for(int j=0;j<h;j++){
            double t=j/(double)(h-1);
            double a=Math.sqrt(1.-(1-t)*(1-t));
            int m=(int)(a*w*.53),shift=(int)(w*(.2-.35*t));
            for(int k=-m;k<=m;k++){
                double f=(k+m)/(2.*m+1);
                double v=f<.6?.17*f+.12*t:.56+.33*t;
                if(f>.57&&f<.62)v=0;
                if(k==-m||j==0)v=0;
                if(j>7&&k!=-m&&(int)(f*80)%9==1)v+=.23;
                dot(x+k+shift,y-h+j,mix(edge,shadow,v));
            }
        }
        for(int i=0;i<3;i++)stripe(x-w/2,y-i*2,w+3,i==1?lit:shadow);
    }
    void water(){
        for(int y=146;y<183;y++){
            int c=mix(sea,sea2,(y-146)/34.);
            for(int x=0;x<W;x++){
                int q=c;
                if(x>=312&&r(10)>2){
                    int v=pix[(145-(y-146)*2/3)*W+Math.min(W-1,Math.max(0,x+range(-5,5)))];
                    q=mix(c,v,.43-(y-146)*.009);
                }
                if(kind<=CLOUDS)q=mix(q,lit,Math.max(0,1-Math.abs(x-sx)/61.)*.44);
                dot(x,y,q);
            }
            for(int j=0;j<63;j++){
                int x=r(W),n=r(11)+1;
                stripe(x,y,n,mix(pix[x+y*W],r(3)==0?foam:shade,.06+r(23)/100.));
            }
        }
    }
    void palm(){
        int bark=mix(deep,trim,.2);
        for(int i=0;i<8;i++){
            line(491-i,186,469-i,81,bark);
            line(469-i,81,453-i,42,bark);
        }
        for(int j=0;j<21;j++){
            int y=47+j*6,x=456+(int)(j*1.49);
            stripe(x-7,y,6,shade);stripe(x-6,y+1,3,trim);
        }
        for(int q=0;q<14;q++){
            int dir=q%3==0?1:-1;
            double a=range(13,47),b=range(2,60),len=range(39,99);
            if(q==3||q==5){a=57;b=-9;len=31;}
            for(int j=0;j<70;j++){
                double t=j/69.;
                int x=451+(int)(t*dir*len),y=45+(int)(-a*3*t*(1.-t)+t*b);
                int n=(int)((8+r(14))*Math.sin(t*3.1))+1;
                int k=mix(deep,tone(0x217b77,0xa25556,0x254276,0x305459),q%2==0?.48:.18);
                if(j%4!=1){
                    line(x,y,x+dir*n/2,y+n,k);
                    line(x,y,x+dir*n/3,y+n*2/3,shade);
                    if(j%3==0)line(x,y,x+dir*n/4,y+n/2,deep);
                }
                box(x,y,2,2,bark);
            }
        }
    }
    void ledge(){
        box(0,179,W,37,deep);
        box(0,179,W,5,trim);
        box(0,179,W,1,mix(trim,lit,.64));
        box(0,184,W,3,shade);
        for(int x=-10;x<W;x+=54){
            line(x,183,x+3,179,deep);line(x+1,183,x+4,179,mix(trim,lit,.55));
            box(x,184,1,3,deep);box(x,187,52,1,mix(shade,deep,.6));
            for(int j=0;j<7;j++)stripe(x+r(46),180+r(4),r(10),mix(trim,r(2)==0?deep:lit,.24));
        }
        for(int j=0;j<102;j++)stripe(r(W),188+r(27),r(13),mix(deep,shade,.22));
        for(int j=0;j<27;j++){
            int x=j<18?range(429,489):range(310,361);
            tuft(x,183+r(25),range(4,21),j%3==0);
        }
        for(int j=0;j<28;j++)tuft(range(318,486),222,range(5,20),r(4)==0);

    }
    void tuft(int x,int y,int h,boolean flower){
        int leaf=tone(0x349887,0x687377,0x2f4463,0x3e796e);
        int lime=tone(0xb3d963,0xffb362,0x6598a1,0x9db885);
        for(int j=0;j<7;j++){
            int k=range(-8,8),a=y-r(h)-2;
            line(x,y,x+k,a,deep);
            line(x+1,y,x+k+1,a,leaf);
            line(x+k+1,a,x+k+2,a-3,r(3)==0?lime:leaf);
        }
        if(flower){
            int p=r(3)==0?0xff9c7d:0xffffda;
            box(x,y-h,1,h,leaf);spark(x,y-h,2,p);dot(x,y-h,0xffad37);
        }
    }
    void frame(int f){
        System.arraycopy(back,0,pix,0,back.length);
        if(kind<=CLOUDS){
            for(int i=0;i<109;i++){
                int a=hash(i,52),b=hash(i,2);
                int step=(f/2+i)%27;
                int x=sx+(a%95-47)*(12+b%30)/47-2+step/7;
                int y=146+b%32;
                if(step>14)continue;
                int space=1+step/4;
                int color=mix(pix[x+y*W],lit,(14-step)/14.);
                stripe(x,y,space,color);
                if(step==2&&i%7==0)spark(x,y,1,color);
            }
            if(dark){
                for(int i=0;i<18;i++){
                    int st=(f+i*11)%71;
                    if(st<7)spark(20+hash(i,3)%328,5+hash(i,6)%74,(st>1&&st<5)?1:0,0xffedcc);
                }
            }else{
                int base=365-(f/4)%470;
                gull(base,45+(int)(5*Math.sin(f*.022)),f);
                gull(base+19,34+(int)(6*Math.sin(.023*f)),f+18);
                gull(base+32,49+(int)(4*Math.sin(.032*f)),f+43);
            }
        }
        harbor.render(f);
        if(wet||kind==SNOW){
            int count=kind==STORM?240:kind==SNOW?84:122;
            for(int i=0;i<count;i++){
                int a=hash(31,i),sp=kind==SNOW?1+a%2:4+a%7;
                int y=(hash(i,64)%233+sp*f/2)%233-16;
                int x=Math.floorMod(a%480-f*sp/8+(kind==SNOW?(int)(5*Math.cos((i+f)*.13)):0),W);
                if(kind==SNOW)box(x,y,sp,sp,0xfffaff);
                else for(int j=0;j<=sp;j++)wash(x-j/4,y+j,0xdfefff,.09+j*.035);
                if(wet&&y>145&&y<180&&i%7==0)stripe(x,y,4,foam);
            }
        }
    }
    void gull(int x,int y,int f){
        int c=shade,k=(int)Math.round(2*Math.sin(.27*f));
        line(x,y,x+3,y-2,c);line(x,y,x-3,y-1,c);
        line(x+3,y-2,x+6,y-1+k,c);line(x-3,y-1,x-5,y+k,c);
        stripe(x-1,y,3,0xfffada);
    }
}
