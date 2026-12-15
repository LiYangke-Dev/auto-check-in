package com.autocheck.app;
import java.util.Locale;
public class MockRuleTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void invalid(String lat,String lng){check(MockRule.parse(lat,lng)==null);}
 public static void main(String[] args){
  check(MockRule.valid(-90,-180)&&MockRule.valid(90,180)&&MockRule.valid(0,0)&&MockRule.valid(-0.0,0.0));
  check(MockRule.valid(90,-180)&&MockRule.valid(-90,180));
  check(!MockRule.valid(90.000001,0)&&!MockRule.valid(-90.000001,0));
  check(!MockRule.valid(0,180.000001)&&!MockRule.valid(0,-180.000001));
  check(!MockRule.valid(Double.NaN,0)&&!MockRule.valid(0,Double.NaN));
  check(!MockRule.valid(Double.POSITIVE_INFINITY,0)&&!MockRule.valid(0,Double.NEGATIVE_INFINITY));
  check(!MockRule.valid(Double.MAX_VALUE,0)&&!MockRule.valid(0,-Double.MAX_VALUE));
  double[] p=MockRule.parse(" 39.9042 "," -116.4074 ");
  check(p!=null&&p.length==2&&p[0]==39.9042&&p[1]==-116.4074);
  p=MockRule.parse("+12.5","0");
  check(p!=null&&p[0]==12.5&&p[1]==0);
  p=MockRule.parse(".5","-90");
  check(p!=null&&p[0]==0.5&&p[1]==-90);
  p=MockRule.parse("1e1","-1.8E2");
  check(p!=null&&p[0]==10&&p[1]==-180);
  p=MockRule.parse("-0","0");
  check(p!=null&&p[0]==0&&p[1]==0);
  p=MockRule.parse("\t39.9\n"," \n-116.4\t");
  check(p!=null&&p[0]==39.9&&p[1]==-116.4);
  p=MockRule.parse("90","-180");
  check(p!=null&&p[0]==90&&p[1]==-180);
  for(String[] bad:new String[][]{
   {"90.000001","0"},{"-90.000001","0"},{"0","180.000001"},{"0","-180.000001"},
   {"NaN","0"},{"0","NaN"},{"Infinity","0"},{"0","-Infinity"},{"1e999","0"},
   {"","0"},{" ","0"},{"0",""},{"\t","0"},
   {"12abc","0"},{"0","12 34"},{"0","1,5"},{"0","0x1p0"},{"0","1.0d"},{"0","1.0f"},
   {"0\n1","0"},{"+","0"},{"--1","0"},{"1e","0"},{"1.2.3","0"}}){
   invalid(bad[0],bad[1]);
  }
  invalid(null,"0"); invalid("0",null); invalid(null,null);
  Locale original=Locale.getDefault();
  try{
   Locale.setDefault(Locale.GERMANY);
   check(MockRule.format(39.9042,116.4074).equals("39.904200, 116.407400"));
   check(MockRule.format(-33.8688,151.2093).equals("-33.868800, 151.209300"));
   check(MockRule.format(12.3456789,-98.7654321).equals("12.345679, -98.765432"));
   check(MockRule.format(90,180).equals("90.000000, 180.000000"));
   check(MockRule.format(0,0).equals("0.000000, 0.000000"));
   String[] parts=MockRule.format(23.1234564,-179.9999994).split(", ");
   double[] round=MockRule.parse(parts[0],parts[1]);
   check(round!=null&&Math.abs(round[0]-23.1234564)<1e-6&&Math.abs(round[1]+179.9999994)<1e-6);
  }finally{Locale.setDefault(original);}
  System.out.println("MockRule bounds, parsing and formatting passed");
 }
}
