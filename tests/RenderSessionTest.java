import app.chatgpt.flow.RenderSession;
class RenderSessionTest {
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);}
 public static void main(String[] args){
  Object activity=new Object();RenderSession session=new RenderSession();
  ok(!session.visualsAllowed(true,true,true),"No activity");
  ok(!session.pause()&&!session.resume(null),"Ignore callbacks without an owner");
  ok(session.resume(activity),"First resume starts recovery");
  long first=session.newRefresh();
  ok(!session.resume(activity)&&session.current(first),"Duplicate resume keeps scheduled recovery valid");
  ok(session.current(first)&&session.isResumed(),"Foreground refresh");
  ok(session.pause(),"First pause tears down the frame loop");
  ok(!session.pause(),"Duplicate pause skips teardown");
  ok(!session.current(first)&&!session.isResumed(),"Cancel frame work while paused");
  ok(session.visualsAllowed(true,true,true),"Preserve materials for background render caches");
  ok(session.resume(activity),"A real return of the same activity must run recovery");
  long second=session.newRefresh();
  ok(session.current(second)&&!session.current(first),"Resume with fresh recovery generation");
  long focus=session.newRefresh();ok(session.current(focus)&&!session.current(second),"Focus recovery replaces earlier work");
  ok(!session.visualsAllowed(true,false,true)&&!session.visualsAllowed(false,true,true),"Honor switches");
  ok(session.featureAllowed(true,true)&&!session.featureAllowed(false,true)&&!session.featureAllowed(true,false),"Independent liquid glass gate honors feature and whitelist");
  ok(!session.visualsAllowed(true,true,false),"Honor APK version gate");
  Object replacement = new Object();
  ok(session.resume(replacement)&&!session.current(focus),"A different owner starts a new foreground session");
  long recreated=session.newRefresh();
  ok(!session.resume(replacement)&&session.current(recreated),"Recreated activity is deduplicated by identity");
  session.destroy();
  ok(!session.visualsAllowed(true,true,true)&&!session.featureAllowed(true,true)&&!session.current(recreated),"Drop destroyed activity");
  ok(session.resume(activity)&&session.isResumed(),"A new session can start after destroy");
  System.out.println("PASS: background material retention, animation suspension, foreground generations, focus recovery and teardown");
 }
}
