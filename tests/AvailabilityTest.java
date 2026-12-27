package local.passkey.switcher;
import java.util.*;

public class AvailabilityTest {
 static final String A="a/a.Pass",B="b/b.Pass",F="a/a.Fill",H="b/b.Fill";
 static int count;
 public static void main(String[] args){
  for(int mask=0;mask<16;mask++){
   Set<String> keys=new HashSet<>(),fills=new HashSet<>();
   if((mask&1)!=0)keys.add(A);
   if((mask&2)!=0)keys.add(B);
   if((mask&4)!=0)fills.add(F);
   if((mask&8)!=0)fills.add(H);
   for(String enabled:new String[]{null,"","a/.Pass","b/.Pass","a/.Pass:b/.Pass"})
   for(String primary:new String[]{null,"","a/.Pass","b/.Pass"})
   for(String fill:new String[]{null,"",F,H}){
    String[] old={enabled,primary,fill};
    for(String key:new String[]{A,B}){
     String target=key.equals(A)?F:H;
     String[] cred=Choices.credentials(old,List.of(key),key);
     String[] together=Choices.fill(cred,target);
     verify(old,together,keys,fills,true,!keys.contains(key)||!fills.contains(target));
     verify(old,cred,keys,fills,false,!Arrays.equals(old,cred)&&!keys.contains(key));
     verify(old,Choices.fill(old,target),keys,fills,false,!target.equals(fill)&&!fills.contains(target));
    }
    verify(old,new String[]{"","",fill},keys,fills,false,false);
    verify(old,Choices.fill(old,""),keys,fills,false,false);
   }
  }
  System.out.println("PASS "+count+" service availability scenarios");
 }
 static void verify(String[] old,String[] goal,Set<String> keys,Set<String> fills,boolean both,boolean missing){
  if(Choices.missing(old,goal,keys,fills,both).isEmpty()==missing)
   throw new AssertionError(Arrays.toString(old)+" -> "+Arrays.toString(goal));
  count++;
 }
}
