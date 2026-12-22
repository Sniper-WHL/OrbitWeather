package dev.orbitweather.coast;

import java.util.Arrays;
import java.util.Random;

/** 480 x 216 at 5 physical pixels per dot on the SP200. No bitmap filtering. */
class Pixels {
    static final int W=480,H=216;
    final int[] pix=new int[W*H];
    final Random rand=new Random();
    int r(int n){return rand.nextInt(n);}
    int range(int a,int b){return a+r(b-a+1);}
    static int hash(int x,int y){
        int v=x*3191333+y*652157;
        v=((v>>>16)^v)*0x45d9f3b;
        v=((v>>>16)^v)*0x45d9f3b;
        return (v^(v>>>16))&0x7fffffff;
    }
    static int mix(int a,int b,double t) {
        if(t<=0)return a; if(t>=1)return b;
        int k=(int)(256*t),j=256-k;
        return ((((a&0xff00ff)*j+(b&0xff00ff)*k)&0xff00ff00)|
          (((a&0xff00)*j+(b&0xff00)*k)&0xff0000))>>>8;
    }
    void dot(int x,int y,int c){if(x>=0&&y>=0&&x<W&&y<H)pix[x+y*W]=0xff000000|c;}
    void wash(int x,int y,int c,double amount){
        if(x>=0&&y>=0&&x<W&&y<H)dot(x,y,mix(pix[x+y*W],c,amount));
    }
    void box(int x,int y,int w,int h,int c){
        int a=Math.max(0,x),b=Math.min(W,x+w);
        if(a>=b)return;
        for(int j=Math.max(0,y); j<Math.min(H,y+h);j++) Arrays.fill(pix,j*W+a,j*W+b,c|0xff000000);
    }
    void stripe(int x,int y,int w,int c){box(x,y,w,1,c);}
    void line(int x,int y,int u,int v,int c){
        int dx=Math.abs(u-x),dy=-Math.abs(v-y),sx=x<u?1:-1,sy=y<v?1:-1,err=dx+dy;
        for(;;){dot(x,y,c); if(x==u&&y==v)return;
            int e=err*2;if(e>=dy){err+=dy;x+=sx;}if(e<=dx){err+=dx;y+=sy;}}
    }
    void oval(int x,int y,int w,int h,int c){
        for(int j=-h;j<=h;j++){
            int k=(int)Math.sqrt(w*w*(1.-j*(double)j/(h*h+.25)));
            stripe(x-k,y+j,2*k+1,c);
        }
    }
    void circ(int x,int y,int rad,int c){oval(x,y,rad,rad,c);}
    void spark(int x,int y,int s,int color){
        stripe(x-s,y,s*2+1,color);box(x,y-s,1,s*2+1,color);
    }
    void sprite(String[] art,int x,int y,int size,int[] colors){
        for(int j=0;j<art.length;j++){
            String row=art[j];
            for(int i=0;i<row.length();i++){
                int c=row.charAt(i)-'0';
                if(c>=0&&c<colors.length)box(x+i*size,y+j*size,size,size,colors[c]);
            }
        }
    }
}
