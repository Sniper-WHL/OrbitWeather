package dev.orbitweather.coast;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import javax.imageio.ImageIO;
import java.io.*;
class Inspect {
    static void save(Pixels p,String file)throws Exception{
        BufferedImage base=new BufferedImage(480,216,BufferedImage.TYPE_INT_ARGB);
        base.setRGB(0,0,480,216,p.pix,0,480);
        BufferedImage out=new BufferedImage(1440,648,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=out.createGraphics();
        g.drawImage(base,0,0,1440,648,null);g.dispose();
        ImageIO.write(out,"png",new File(file));
    }
    public static void main(String[] args)throws Exception{
        Coast s=new Coast();
        int n=0;
        for(int k=0;k<7;k++)for(int j=0;j<6;j++){
            int height=new int[]{48,65,93,108,114,52}[j];
            double night=j==5?1:j==4?.45:0;
            s.paint(k,j>=2&&j!=5?1:0,night,height);
            for(int f:new int[]{0,34,1054,999999}){
                s.frame(f);
                Marks.clock(s,29,47,23,58);
                Marks.weather(s,45,148,k,night>.5,2);
                for(int c:s.pix)if((c>>>24)!=255)throw new IllegalStateException("Scene not opaque");
                n++;
            }
            s.frame(51);
            if(k==0&&j==3)save(s,"golden.png");
            if(k==0&&j==5)save(s,"moon.png");
            if(k==4&&j==1)save(s,"raining.png");
        }
        for(int i=0;i<1440;i++)Marks.clock(s,29,47,i/60,i%60);
        System.out.println(n+" sky and weather combinations rendered; tested every one of the 1440 HH:mm states.");
    }
}
