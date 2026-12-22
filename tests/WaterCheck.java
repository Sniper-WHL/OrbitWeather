package dev.orbitweather.coast;
import java.util.Arrays;
class WaterCheck{
    static void require(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    public static void main(String[] args)throws Exception{
        Coast c=new Coast();
        int n=0;int[] before=new int[480*216];
        for(int k=0;k<7;k++){
            for(int night=0;night<=1;night++){
                c.paint(k,night==0?.46:1,night,night==0?87:52);
                for(int wind:new int[]{0,2,8}){
                    c.harbor.breeze(wind,wind==2?1:-1);
                    for(int t=0;t<4800;t+=11){
                        c.frame(t);
                        if(t%40==0){
                            for(int p:c.pix)require(p>>>24==255,"transparent pixel");
                        }
                        n++;
                    }
                }
            }
        }
        c.paint(0,.32,0,90);
        System.arraycopy(c.back,0,c.pix,0,c.pix.length);
        c.harbor.render(0);
        for(int row=0;row<216;row++)for(int col=0;col<480;col++)
            if(row<118||row>=179||col<220&&row<146)require(c.pix[row*480+col]==c.back[row*480+col],"sky or dashboard overwritten");
        c.harbor.breeze(2,1);
        c.frame(40);System.arraycopy(c.pix,0,before,0,before.length);
        c.frame(40);require(Arrays.equals(before,c.pix),"motion-off is not stable");
        c.harbor.splash(366,163,35);
        c.frame(40);require(!Arrays.equals(before,c.pix),"no touch event");Inspect.save(c,"ripple12.png");
        c.harbor.splash(228,138,41);c.harbor.splash(478,180,44);
        for(int tick=40;tick<90;tick++)c.frame(tick);
        c.paint(0,1,1,52);c.harbor.splash(357,168,1240);c.frame(1245);Inspect.save(c,"bluelight.png");
        c.frame(8639999);c.frame(0);
        c.paint(0,.98,0,102);c.frame(1472);Inspect.save(c,"junk.png");
        System.out.println("PASS "+n+" marine frames, 7 weathers, 2 lighting states, 3 wind levels. Scene bounds, frozen animation, touch and clock wrap passed.");
    }
}
