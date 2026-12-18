package android.graphics;
public class Rect {
 public int left,top,right,bottom;
 public Rect(){}
 public Rect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}
 public int width(){return right-left;}
 public int height(){return bottom-top;}
 public boolean contains(Rect r){return left<=r.left&&top<=r.top&&right>=r.right&&bottom>=r.bottom;}
 public boolean isEmpty(){return right<=left||bottom<=top;}
}
