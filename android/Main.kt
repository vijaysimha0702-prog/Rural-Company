package rc
import android.app.*
import android.os.Bundle
import android.widget.*
import android.view.*
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.net.Uri
import android.text.*
import org.json.*
import java.net.*
import java.time.*
import java.util.UUID

class Main:Activity(){
 val partner by lazy{packageName.endsWith("partner")}
 val explore by lazy{Explore(this)}
 val green=Color.rgb(0,106,93)
 val ink=Color.rgb(6,41,59)
 val cream=Color.rgb(244,247,248)
 val cart=mutableMapOf<Int,Int>()
 var data=Demo.initial()
 var tab="Home"
 var url=""
 var key=""
 var busy=false
 var address=""
 var dateIndex=0
 var payIndex=0
 var timeIndex=0
 lateinit var page:LinearLayout
 fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 fun LinearLayout.panel(horizontal:Boolean=false,box:Boolean=false):LinearLayout{
  val l=LinearLayout(context)
  l.orientation=if(horizontal)0 else 1
  l.gravity=Gravity.CENTER_VERTICAL
  if(box){
   l.background=GradientDrawable().apply{setColor(Color.WHITE);cornerRadius=dp(18).toFloat()}
   l.setPadding(dp(12),dp(10),dp(12),dp(10))
  }
  addView(l,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
  return l
 }
 fun LinearLayout.label(s:String,size:Int=15,bold:Boolean=false,stretch:Boolean=false):TextView{
  val v=TextView(context)
  v.text=s;v.textSize=size.toFloat();v.setTextColor(if(bold)ink else green)
  if(bold)v.setTypeface(null,1)
  v.setPadding(0,dp(5),0,dp(5))
  addView(v,LinearLayout.LayoutParams(if(stretch)0 else -1,-2,if(stretch)1f else 0f))
  return v
 }
 fun LinearLayout.btn(s:String,wide:Boolean=false,action:()->Unit){
  val v=Button(context)
  v.text=s;v.isAllCaps=false;v.textSize=14f;v.setTextColor(Color.WHITE)
  v.background=GradientDrawable().apply{setColor(green);cornerRadius=dp(14).toFloat()}
  v.minWidth=dp(44);v.minimumWidth=dp(44);v.setPadding(dp(10),0,dp(10),0)
  v.setOnClickListener{if(!busy)action()}
  addView(v,LinearLayout.LayoutParams(if(wide)0 else -2,dp(48),if(wide)1f else 0f).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
 }
 fun LinearLayout.field(h:String,s:String=""):EditText{
  val v=EditText(context);v.hint=h;v.setText(s);v.isSingleLine=true;v.setTextColor(ink)
  addView(v,LinearLayout.LayoutParams(-1,-2));return v
 }
 fun LinearLayout.pick(items:List<String>,index:Int):Spinner{
  val v=Spinner(context);v.adapter=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,items)
  v.setSelection(index);addView(v,LinearLayout.LayoutParams(-1,dp(54)));return v
 }
 fun notice(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
 override fun onCreate(b:Bundle?){
  super.onCreate(b)
  tab=if(partner)"Jobs" else "Home"
  if(android.os.Build.VERSION.SDK_INT>=33)onBackInvokedDispatcher.registerOnBackInvokedCallback(0){navigateBack()}
  render()
 }
 fun navigateBack(){
  if(partner&&tab=="Jobs")finish() else explore.back()
 }
 @Deprecated("Legacy Android")
 override fun onBackPressed(){navigateBack()}
 override fun onResume(){super.onResume();if(!busy&&tab in listOf("Home","Jobs"))request()}
 fun remote(path:String,q:JSONObject):JSONObject{
  if(url.isBlank()){
   val res=contentResolver.call(Uri.parse("content://com.ruralcompany.app.demo"),path,q.toString(),null)
   return JSONObject(res?.getString("data")?:error("Install and open Rural Company first"))
  }
  val c=URL(url+"/api/"+path).openConnection() as HttpURLConnection
  try{
   c.instanceFollowRedirects=false;c.connectTimeout=6000;c.readTimeout=8000
   c.setRequestProperty("X-Key",key)
   if(path!="state"){
    c.doOutput=true;c.setRequestProperty("Content-Type","application/json")
    c.outputStream.use{it.write(q.toString().toByteArray())}
   }
   val code=c.responseCode
   if(code !in 200..299)error(when(code){409->"Booking changed or slot taken. Refresh.";402->"Test payment declined";403->"Check your role key";else->"Request failed ($code)"})
   return if(path=="state")JSONObject(c.inputStream.bufferedReader().use{it.readText()}) else JSONObject()
  }finally{c.disconnect()}
 }
 fun request(path:String="state",q:JSONObject=JSONObject()){
  if(busy)return
  busy=true
  Thread{
   try{
    Log.i("Rural","Request "+path+" partner="+partner)
    val result=remote(path,q)
    runOnUiThread{
     busy=false
     if(path=="jobs"){cart.clear();tab="Jobs";notice("Booking saved")}
     if(path!="state"&&url.isNotBlank())request()
     else{data=result;render()}
    }
   }catch(e:Exception){
    Log.w("Rural","Failed "+path+" "+e.javaClass.simpleName)
    runOnUiThread{busy=false;notice(if(url.isBlank()&&partner&&e is IllegalArgumentException)"Open the customer app first, then refresh" else e.message?:"Unable to refresh")}
   }
  }.start()
 }
 fun render(){
  val root=LinearLayout(this);root.orientation=1
  val home=tab=="Home"
  val custom=!partner&&tab !in listOf("Cart","Jobs","Connect")
  root.setBackgroundColor(if(home)explore.navy else if(custom)Color.WHITE else cream)
  val x=if(partner)dp(16) else 0
  val y=if(partner)dp(10) else 0
  @Suppress("DEPRECATION")
  if(android.os.Build.VERSION.SDK_INT<35)window.statusBarColor=explore.navy
  if(android.os.Build.VERSION.SDK_INT>=35)window.insetsController?.setSystemBarsAppearance(if(home)0 else 8,8)
  root.setPadding(x,y,x,y)
  if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener{v,w->
   val bars=w.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
   v.setPadding(x+bars.left,y+bars.top,x+bars.right,y+bars.bottom);w
  }
  if(partner)root.panel(true).apply{
   label(if(partner)"Rural Partner" else "Rural Company",22,true,true)
   btn(if(url=="")"Demo" else "Server"){tab="Connect";render()}
  }
  val scroll=ScrollView(this);scroll.isVerticalScrollBarEnabled=false;scroll.setBackgroundColor(if(custom)Color.WHITE else cream);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  page=LinearLayout(this);page.orientation=1;scroll.addView(page)
  val services=data.getJSONArray("services")
  val jobs=data.getJSONArray("jobs")
  val list=(0 until services.length()).map{services.getJSONObject(it)}
  val total=list.sumOf{(cart[it.getInt("id")]?:0)*it.getInt("price")}
  if(custom){
   when(tab){
    "Home"->explore.home(page)
    "Detail"->explore.detail(page)
    "Account"->explore.account(page)
    else->explore.browse(page)
   }
  }else with(page){
   if(!partner)setPadding(dp(16),dp(12),dp(16),dp(12))
   if(url.isBlank())label("On-device demo  •  Use sample data only",13)
   when(tab){
    "Connect"->{
     label("Test connection",26,true)
     label("Leave blank for two apps on this phone. Server mode needs a shared HTTPS address and your role key. Settings last for this session.")
     val host=field("HTTPS server",url)
     val token=field("Role key",key);token.inputType=129
     btn("Apply"){
      val u=host.text.toString().trim().trimEnd('/')
      if(u!=""&&!u.startsWith("https://"))notice("Use HTTPS")
      else{url=u;key=token.text.toString();cart.clear();data=Demo.initial();tab=if(partner)"Jobs" else "Home";render();request()}
     }
    }
    "Jobs"->{
     panel(true).apply{label(if(partner)"Work queue" else "My bookings",24,true,true);btn("Refresh"){request()}}
     if(jobs.length()==0)label(if(partner)"Install the customer app on this phone and book a service, then refresh." else "Your first booking will appear here.")
     for(i in jobs.length()-1 downTo 0){
      val j=jobs.getJSONObject(i);val status=j.getString("status")
      panel(box=true).apply{
       label(status+"   /   "+j.getString("slot").replace("T","  "),14)
       label(j.getString("items"),18,true);label(j.getString("address"))
       label("₹"+j.getInt("total")+"  ·  "+j.getString("payment"),16,true)
       val next=if(partner)mapOf("OPEN" to "ACCEPTED","ACCEPTED" to "STARTED","STARTED" to "DONE")[status] else if(status=="OPEN")"CANCELLED" else null
       if(next!=null)btn(mapOf("ACCEPTED" to "Accept job","STARTED" to "Start work","DONE" to "Complete","CANCELLED" to "Cancel booking").getValue(next)){
        AlertDialog.Builder(this@Main).setMessage("Change status to "+next+"?").setPositiveButton("Confirm"){_,_->request("jobs/"+j.getString("id")+"/"+next)}.setNegativeButton("Back",null).show()
       }
      }
     }
    }
    else->{
     label("Your cart",26,true)
     val cards=panel()
      list.forEach{s->
       val id=s.getInt("id");val n=cart[id]?:0
       if(n>0){
        cards.panel(true,true).apply{
         with(explore){pic("service$id",52,52,12);gap(9)}
         label(s.getString("name")+"\n₹"+(s.getInt("price")*n),15,true,true)
         if(n>0){btn("−"){cart[id]=n-1;render()};label("  "+n+"  ",16,true).layoutParams.width=-2}
         if(n<9)btn(if(n==0)"Add" else "+"){cart[id]=n+1;render()}
        }
       }
      }
     if(cards.childCount==0)cards.label("Add a service from Home.")
     if(total>0){
      panel(box=true).apply{
       label("Payment summary",18,true)
       label("Services   ₹"+total+"    ·    Fees   ₹0")
       label("Total   ₹"+total,18,true)
      }
      label("Schedule your visit",20,true)
      if(address.isBlank())address=explore.prefs.getString("area","").orEmpty()
      val addr=field("House, village or city, PIN",address)
      addr.addTextChangedListener(object:TextWatcher{
       override fun beforeTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){}
       override fun afterTextChanged(s:Editable?){}
       override fun onTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){address=s.toString()}
      })
      val dates=(1L..14L).map{LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(it).toString()}
      val times=listOf("09:00","12:00","16:00")
      val day=pick(dates,dateIndex);val time=pick(times,timeIndex)
      val pay=pick(listOf("Cash after service","Test payment · success","Test payment · decline"),payIndex)
      fun remember(v:Spinner,f:(Int)->Unit){v.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
       override fun onItemSelected(p:AdapterView<*>?,view:View?,i:Int,k:Long){f(i)}
       override fun onNothingSelected(p:AdapterView<*>?){}
      }}
      remember(day){dateIndex=it};remember(time){timeIndex=it};remember(pay){payIndex=it}
      btn("Book test visit · ₹"+total){
       address=addr.text.toString().trim();dateIndex=day.selectedItemPosition;timeIndex=time.selectedItemPosition;payIndex=pay.selectedItemPosition
       if(address.length !in 5..200)notice("Enter an address of 5–200 characters")
       else request("jobs",JSONObject().put("id",UUID.randomUUID().toString()).put("address",address).put("cart",JSONObject(cart.filterValues{it>0}.mapKeys{it.key.toString()})).put("slot",dates[dateIndex]+"T"+times[timeIndex]).put("payment",listOf("CASH","TEST","DECLINE")[payIndex]))
      }
     }
    }
   }
  }
  if(partner)root.panel(true).apply{
   btn("My jobs",true){tab="Jobs";render();request()}
  }else explore.bottom(root,total)
  setContentView(root)
 }
}
