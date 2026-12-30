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
 val green=Color.rgb(14,91,68)
 val ink=Color.rgb(23,50,44)
 val cream=Color.rgb(244,247,242)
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
  render()
 }
 override fun onResume(){super.onResume();if(!busy&&tab!="Cart"&&tab!="Connect")request()}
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
  val root=LinearLayout(this);root.orientation=1;root.setBackgroundColor(cream)
  root.setPadding(dp(16),dp(12),dp(16),dp(8))
  if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener{v,w->
   val bars=w.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
   v.setPadding(dp(16)+bars.left,dp(12)+bars.top,dp(16)+bars.right,dp(8)+bars.bottom);w
  }
  root.panel(true).apply{
   label(if(partner)"Rural Partner" else "Rural Company",22,true,true)
   btn(if(url=="")"Demo" else "Server"){tab="Connect";render()}
  }
  val scroll=ScrollView(this);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  page=LinearLayout(this);page.orientation=1;scroll.addView(page)
  val services=data.getJSONArray("services")
  val jobs=data.getJSONArray("jobs")
  val list=(0 until services.length()).map{services.getJSONObject(it)}
  val total=list.sumOf{(cart[it.getInt("id")]?:0)*it.getInt("price")}
  with(page){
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
     val home=tab=="Home"
     label(if(home)"What needs fixing?" else "Your visit",26,true)
     val search=if(home)field("Search services") else null
     val cards=panel()
     fun show(filter:String){
      cards.removeAllViews()
      list.forEach{s->
       val id=s.getInt("id");val n=cart[id]?:0
       if((home||n>0)&&s.getString("name").contains(filter,true)){
        cards.panel(true,true).apply{
         label(s.getString("name")+"\n₹"+s.getInt("price"),16,true,true)
         if(n>0){btn("−"){cart[id]=n-1;render()};label("  "+n+"  ",16,true).layoutParams.width=-2}
         if(n<9)btn(if(n==0)"Add" else "+"){cart[id]=n+1;render()}
        }
       }
      }
      if(cards.childCount==0)cards.label(if(home)"No services found" else "Add a service from Home.")
     }
     show("")
     search?.addTextChangedListener(object:TextWatcher{
      override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
      override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){show(s.toString())}
      override fun afterTextChanged(s:Editable?){}
     })
     if(!home&&total>0){
      label("Visit details   ·   ₹"+total,20,true)
      val addr=field("House, village or city, PIN",address)
      val dates=(1L..14L).map{LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(it).toString()}
      val times=listOf("09:00","12:00","16:00")
      val day=pick(dates,dateIndex);val time=pick(times,timeIndex)
      val pay=pick(listOf("Cash after service","Test payment · success","Test payment · decline"),payIndex)
      btn("Book test visit · ₹"+total){
       address=addr.text.toString().trim();dateIndex=day.selectedItemPosition;timeIndex=time.selectedItemPosition;payIndex=pay.selectedItemPosition
       if(address.length !in 5..200)notice("Enter an address of 5–200 characters")
       else request("jobs",JSONObject().put("id",UUID.randomUUID().toString()).put("address",address).put("cart",JSONObject(cart.filterValues{it>0}.mapKeys{it.key.toString()})).put("slot",dates[dateIndex]+"T"+times[timeIndex]).put("payment",listOf("CASH","TEST","DECLINE")[payIndex]))
      }
     }
    }
   }
  }
  root.panel(true).apply{
   if(!partner){btn("Home",true){tab="Home";render()};btn("Cart · "+cart.values.sum(),true){tab="Cart";render()}}
   btn(if(partner)"My jobs" else "Bookings",true){tab="Jobs";render();request()}
  }
  setContentView(root)
 }
}
