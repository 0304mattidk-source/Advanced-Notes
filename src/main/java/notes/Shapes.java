package notes;

enum Shapes {
    Box, Ellipse, Triangle, Arrow;
    interface Stroke {void line(int x,int y,int u,int v);}
    void paint(int x,int y,int u,int v,boolean solid,Stroke pen){
        int l=Math.min(x,u),r=Math.max(x,u),t=Math.min(y,v),b=Math.max(y,v);
        if(l==r || t==b){
            if(this!=Arrow || (x==u && y==v)){pen.line(x,y,u,v);return;}
        }
        int cx=(l+r)/2;
        switch(this){
            case Box -> {
                if(solid)for(int j=t;j<=b;j++)pen.line(l,j,r,j);
                else {pen.line(l,t,r,t);pen.line(r,t,r,b);pen.line(r,b,l,b);pen.line(l,b,l,t);}
            }
            case Triangle -> {
                if(solid)for(int j=t;j<=b;j++){
                    double progress=(j-t)/(double)(b-t);
                    pen.line(cx-(int)Math.round(progress*(cx-l)),j,cx+(int)Math.round(progress*(r-cx)),j);
                }else{pen.line(cx,t,l,b);pen.line(l,b,r,b);pen.line(r,b,cx,t);}
            }
            case Ellipse -> {
                double rx=(r-l)/2d,ry=(b-t)/2d;
                if(solid)for(int j=t;j<=b;j++){
                    double q=(j-t-ry)/ry;
                    double half=rx*Math.sqrt(Math.max(0,1-q*q));
                    pen.line((int)Math.round(l+rx-half),j,(int)Math.round(l+rx+half),j);
                }else{
                    int prevX=r,prevY=(int)Math.round(t+ry);
                    int n=(int)Math.ceil(2*Math.PI*Math.max(rx,ry));
                    for(int i=1;i<=n;i++){
                        double angle=2*Math.PI*i/n;
                        int a=(int)Math.round(l+rx+rx*Math.cos(angle)),c=(int)Math.round(t+ry+ry*Math.sin(angle));
                        pen.line(prevX,prevY,a,c);prevX=a;prevY=c;
                    }
                }
            }
            case Arrow -> {
                pen.line(x,y,u,v);
                double angle=Math.atan2(v-y,u-x),len=Math.min(16,Math.hypot(u-x,v-y)*.4);
                for(double a:new double[]{angle-.55,angle+.55})
                    pen.line(u,v,u-(int)Math.round(len*Math.cos(a)),v-(int)Math.round(len*Math.sin(a)));
            }
        }
    }
}
