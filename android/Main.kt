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
 val updater by lazy{Updater(this)}
 val accountAuth by lazy{AccountAuth(this)}
 val green=Color.rgb(0,106,93)
 val ink=Color.rgb(6,41,59)
 val cream=Color.rgb(247,249,248)
 val secondary=Color.rgb(73,91,98)
 val line=Color.rgb(222,232,231)
 val mint=Color.rgb(232,246,240)
 private var bookingFilter=0
 private var adminUid=""
 private var adminState:JSONObject?=null
 private var adminError=""
 private var adminBusy=false
 fun openAdmin(){
  if(partner)return
  if(accountAuth.cloudIdentity()==null){notice("Sign in to an administrator account first");accountAuth.open();return}
  tab="Admin";loadAdmin()
 }
 private fun loadAdmin(target:String?=null,approve:Boolean=false,upiSettings:Triple<String,Boolean,Boolean>?=null,verifyPayment:String?=null,liveEnabled:Boolean?=null){
  val identity=accountAuth.cloudIdentity()?:return
  if(adminBusy&&adminUid==identity.uid)return
  if(adminUid!=identity.uid){adminState=null;adminUid=identity.uid}
  adminBusy=true;adminError="";render()
  Thread{
   val result=runCatching{
    val api=FirebaseBookings(identity,false,true)
    when{liveEnabled!=null->api.configureLive(liveEnabled);upiSettings!=null->api.configureUpi(upiSettings.first,upiSettings.second,upiSettings.third);verifyPayment!=null->api.verifyUpi(verifyPayment);target!=null->api.decidePartner(target,approve);else->api.adminState()}
   }
   runOnUiThread{
    if(accountAuth.cloudIdentity()?.uid!=identity.uid||adminUid!=identity.uid)return@runOnUiThread
    adminBusy=false
    result.onSuccess{adminState=it}.onFailure{adminState=null;adminError=it.message?:"Unable to load administrator access"}
    if(tab=="Admin")render()
    if(result.isSuccess){if(liveEnabled!=null)notice(if(liveEnabled)"Live bookings enabled" else "Live bookings paused");if(target!=null)notice(if(approve)"Partner approved" else "Partner request rejected");if(upiSettings!=null)notice("UPI settings saved");if(verifyPayment!=null)notice("Receipt manually verified")}
   }
  }.start()
 }
 private fun LinearLayout.adminScreen(){
  val identity=accountAuth.cloudIdentity()
  panel(true).apply{btn("Back"){tab="Account";render()};label("Admin dashboard",24,true,true);btn("Refresh"){loadAdmin()}}
  if(identity==null){label("Sign in to continue",18,true);btn("Sign in"){accountAuth.open()};return}
  if(adminUid!=identity.uid){label("Refresh to check this account",16,true);return}
  if(adminBusy){label("Checking permissions…",16,true);return}
  if(adminError.isNotBlank()){label(adminError,15,true);btn("Retry"){loadAdmin()};return}
  val state=adminState
  if(state?.optBoolean("allowed")!=true){
   panel(box=true).apply{
    label("Administrator access required",20,true)
    label("An owner must authorize this Firebase user ID once. Use Firebase Console only. Ordinary accounts cannot grant themselves access.",14)
    label("Admin ID: "+identity.uid,13)
    btn("Copy admin ID"){
     getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Admin ID",identity.uid));notice("Admin ID copied")
    }
   }
   return
  }
  panel(box=true).apply{
   label("Live service bookings",20,true)
   val enabled=state.optJSONObject("liveSettings")?.optBoolean("enabled",true)?:true
   val decisions=state.optJSONObject("decisions")?:JSONObject()
   val hasPartner=decisions.keys().asSequence().any{decisions.optBoolean(it)}
   label(if(enabled)"Accepting real booking requests" else "Paused · no real booking requests",15,true)
   if(!hasPartner)label("No approved partners yet. Requests can be saved; visits are not confirmed until a partner accepts.",14)
   btn(if(enabled)"Pause live bookings" else "Enable live bookings"){
    AlertDialog.Builder(this@Main).setTitle(if(enabled)"Pause new live bookings?" else "Accept booking requests?").setMessage(if(enabled)"Existing live bookings remain accessible." else "Customers can submit a request even without a partner. A visit is not confirmed until a partner accepts. Advance PhonePe is separately opt-in.").setNegativeButton("Cancel",null).setPositiveButton("Confirm"){_,_->loadAdmin(liveEnabled=!enabled)}.show()
   }
  }
  panel(box=true).apply{
   label("Direct UPI collection",20,true)
   val config=state.optJSONObject("upiConfig")?:JSONObject()
   label(if(config.optBoolean("enabled"))"Enabled for completed live visits" else "Disabled",14,true)
   label(if(config.optBoolean("enabled")&&config.optBoolean("advanceEnabled"))"UPI advance checkout enabled" else "UPI advance checkout disabled",14,true)
   label(config.optString("vpa").ifBlank{"Receiving UPI ID not configured"},14)
   btn("Configure UPI recipient"){
    val form=LinearLayout(this@Main).apply{orientation=1;setPadding(dp(18),dp(8),dp(18),dp(8))}
    val vpa=form.field("Receiving UPI ID",config.optString("vpa"))
    val enabled=CheckBox(this@Main).apply{text="Enable real UPI collection after service";isChecked=config.optBoolean("enabled")};form.addView(enabled)
    val advance=CheckBox(this@Main).apply{text="Enable UPI advance at checkout";isChecked=config.optBoolean("advanceEnabled")};form.addView(advance)
    val dialog=AlertDialog.Builder(this@Main).setTitle("Payment recipient").setMessage("Enable only for real services, after confirming your bank accepts business UPI transfers. Advance checkout requires a manual refund process for cancelled or unassigned visits. Verify the actual bank credit. Never change the recipient while payments are outstanding.").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create()
    dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
     val value=vpa.text.toString().trim()
     if(!value.matches(Regex("[A-Za-z0-9._-]{2,100}@[A-Za-z0-9.-]{2,50}")))notice("Enter a valid UPI ID")
     else if(advance.isChecked&&!enabled.isChecked)notice("Enable real UPI collection first")
     else{dialog.dismiss();loadAdmin(upiSettings=Triple(value,enabled.isChecked,advance.isChecked))}
    }}
    dialog.show()
   }
   val claims=state.optJSONObject("upiClaims")?:JSONObject()
   label("Payment receipts requiring verification",17,true)
   val claimIds=claims.keys().asSequence().toList().sortedBy{if(claims.optJSONObject(it)?.optString("status")=="PENDING")0 else 1}
   if(claimIds.isEmpty())label("No receipts submitted",14)
   for(id in claimIds){
    val claim=claims.optJSONObject(id)?:continue
    panel(box=true).apply{
     val verified=claim.optString("status")=="VERIFIED"
     label(if(verified)"Manually verified" else "Pending bank check",15,true)
     label("₹"+claim.optInt("amount")+" · "+id.take(8),17,true)
     label("Reference: "+claim.optString("reference"),14)
     label("Recipient: "+claim.optString("vpa"),13)
     if(!verified)btn("Verify received payment"){
      AlertDialog.Builder(this@Main).setTitle("Verify against bank statement").setMessage("Confirm the agreed service invoice, exact credited amount, receiving account and unique transaction reference in your bank or PhonePe history. Do not rely on customer screenshots.").setNegativeButton("Cancel",null).setPositiveButton("I confirmed receipt"){_,_->loadAdmin(verifyPayment=id)}.show()
     }
    }
   }
  }
  val apps=state.optJSONObject("applications")?:JSONObject()
  val decisions=state.optJSONObject("decisions")?:JSONObject()
  val ids=apps.keys().asSequence().toList().sortedWith(compareBy<String>{if(!decisions.has(it))0 else if(decisions.optBoolean(it))2 else 1}.thenByDescending{apps.optJSONObject(it)?.optLong("requestedAt")?:0L})
  panel(box=true).apply{
   label("Partner applications",20,true)
   label(ids.count{!decisions.has(it)}.toString()+" pending   ·   "+ids.count{decisions.optBoolean(it)}+" approved   ·   "+ids.count{decisions.has(it)&&!decisions.optBoolean(it)}+" rejected",14)
  }
  if(ids.isEmpty())panel(box=true).apply{label("No partner requests yet",18,true);label("New applications will appear after a partner requests access.",14)}
  for(uid in ids){
   val app=apps.optJSONObject(uid)?:continue
   val approved=decisions.optBoolean(uid)
   val decided=decisions.has(uid)
   panel(box=true).apply{
    label(if(approved)"Approved" else if(decided)"Rejected" else "Pending approval",14,true).apply{
     layoutParams.width=-2;setTextColor(if(approved||!decided)green else Color.rgb(151,49,41));background=surface(if(approved||!decided)mint else Color.rgb(255,242,240),9);setPadding(dp(10),dp(6),dp(10),dp(6))
    }
    label(app.optString("email"),17,true)
    label("Partner ID: "+uid,12)
    val stamp=app.optLong("requestedAt")
    if(stamp>0)label(java.time.Instant.ofEpochMilli(stamp).atZone(java.time.ZoneId.of("Asia/Kolkata")).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm")),13)
    if(!approved&&uid!=identity.uid)panel(true).apply{
     btn(if(decided)"Reconsider & approve" else "Approve",true){
      AlertDialog.Builder(this@Main).setTitle("Approve partner?").setMessage("Grant this account access to open cloud bookings, including real visits when enabled?").setNegativeButton("Cancel",null).setPositiveButton("Approve"){_,_->loadAdmin(uid,true)}.show()
     }
     if(!decided)btn("Reject",true){
      AlertDialog.Builder(this@Main).setTitle("Reject application?").setMessage("This partner will not see cloud jobs. You can reconsider the request later.").setNegativeButton("Cancel",null).setPositiveButton("Reject"){_,_->loadAdmin(uid,false)}.show()
     }
    }
   }
  }
 }
 fun surface(color:Int=Color.WHITE,radius:Int=16,outline:Int?=null)=GradientDrawable().apply{
  setColor(color);cornerRadius=dp(radius).toFloat();outline?.let{setStroke(dp(1),it)}
 }
 val cart=mutableMapOf<Int,Int>()
 var data=Demo.initial()
 var tab="Home"
 var url=""
 var key=""
 var busy=false
 private var localOverride=false
 private var liveSelected=false
 fun liveMode()=firebaseMode()&&liveSelected
 private fun liveReady()=liveMode()&&data.optBoolean("liveEnabled")
 private var activeCloudUid:String?=null
 private var pendingBookingId=""
 private var openAdvanceAfterSave=""
 private var openAdvancePackageAfterSave:String?=null
 private var selectedUpiPackage:String?=null
 private var cloudSavedAddress:JSONObject?=null
 fun firebaseMode()=url.isBlank()&&!localOverride&&accountAuth.cloudIdentity()!=null
 fun bookingModeLabel()=if(liveMode())"Live bookings" else if(firebaseMode())"Cloud test bookings" else if(url.isBlank())"On-device demo" else "Test server"
 private fun cloudIdentity()=if(firebaseMode())accountAuth.cloudIdentity() else null
 fun accountSessionChanged(requestedLive:Boolean=false){
  val uid=cloudIdentity()?.uid
  if(uid==activeCloudUid)return
  liveSelected=requestedLive;activeCloudUid=uid;openAdvanceAfterSave="";openAdvancePackageAfterSave=null;selectedUpiPackage=null;data=Demo.initial();cloudSavedAddress=null;address="";addressDraft=ServiceAddress();bookingPin=null
  bookingName="";bookingMobile="";rememberAddress=false;pendingBookingId="";verified=false
  adminUid="";adminState=null;adminBusy=false;adminError=""
  if(tab=="Admin")tab="Account"
  if(tab=="Checkout"||tab=="Confirmation")tab=if(partner)"Jobs" else "Cart"
  if(!isFinishing&&!isDestroyed){render();if(!busy)request()}
 }
 private fun selectLocalMode(local:Boolean,live:Boolean=false){
  if(busy){notice("Wait for the current request");return}
  liveSelected=live;pendingBookingId="";payIndex=0;selectedUpiPackage=null;bookingFilter=0
  address="";addressDraft=ServiceAddress();bookingPin=null;bookingName="";bookingMobile="";rememberAddress=false;cloudSavedAddress=null
  openAdvanceAfterSave="";openAdvancePackageAfterSave=null;bookingError="";checkoutStep=0;editFromReview=false
  url="";key="";localOverride=local
  accountSessionChanged(live)
  data=Demo.initial();tab=if(partner)"Jobs" else "Home";render();request()
 }
 private fun confirmLiveMode(){
  AlertDialog.Builder(this).setTitle("Switch to real bookings?").setMessage("Live mode may create real service requests. For testing, stay in Cloud test bookings. No real payments are needed to test the apps.").setNegativeButton("Stay in test mode",null).setPositiveButton("Switch to live"){_,_->selectLocalMode(false,true)}.show()
 }
 var address=""
 private var addressDraft=ServiceAddress()
 private var pendingPinAction:((Pair<Double,Double>)->Unit)?=null
 private var bookingName=""
 private var bookingMobile=""
 private var bookingPin:Pair<Double,Double>?=null
 private var rememberAddress=false
 private var locatingBooking=false
 private var locationAttempt=0
 private val paymentKeys=listOf("CASH","UPI","GPAY","PHONEPE","PAYTM","CREDIT_CARD","DEBIT_CARD","WALLET","NET_BANKING","PAY_LATER","DIRECT_UPI","PHONEPE_ADVANCE","CRED","SAMSUNG_PAY","AMAZON_PAY_WALLET","MOBIKWIK_WALLET","LAZYPAY","DECLINE")
 var dateIndex=0
 var payIndex=0
 var timeIndex=0
 var checkoutStep=0
 var editFromReview=false
 var bookingError=""
 var noCall=false
 var lastBookingId=""
 private val checkoutPrefs by lazy{getSharedPreferences("checkout-draft",0)}
 private val paymentMethods=listOf("Pay after service (cash)","UPI · test","Google Pay · test","PhonePe · test","Paytm UPI · test","Credit card · test","Debit card · test","Wallet · test","Net banking · test","Pay later / EMI · test","Pay after service · direct UPI","UPI · pay now","CRED UPI · test","Samsung Pay UPI · test","Amazon Pay wallet · test","MobiKwik wallet · test","LazyPay · test","Decline payment · test")
 private val times=listOf("09:00","12:00","16:00")
 private fun dates()=(1L..14L).map{LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(it).toString()}
 private fun restoreCart(){
  if(partner)return
  runCatching{
   val stored=JSONObject(checkoutPrefs.getString("cart","{}")?:"{}")
   stored.keys().forEach{key->val id=key.toIntOrNull();val count=stored.optInt(key);if(id!=null&&spec(id)!=null&&count in 1..9)cart[id]=count}
   coupon=checkoutPrefs.getString("coupon","").orEmpty().takeIf{it=="RURAL10"}?:""
   noCall=checkoutPrefs.getBoolean("noCall",false)
  }
 }
 private fun saveCart(){
  if(partner||url.isNotBlank())return
  if(cart.values.none{it>0}){coupon="";noCall=false}
  val serialized=JSONObject(cart.filterValues{it>0}.mapKeys{it.key.toString()}).toString()
  if(checkoutPrefs.getString("cart","")!=serialized||checkoutPrefs.getString("coupon","")!=coupon||checkoutPrefs.getBoolean("noCall",false)!=noCall)
   checkoutPrefs.edit().putString("cart",serialized).putString("coupon",coupon).putBoolean("noCall",noCall).apply()
 }
 private fun hideKeyboard(){
  currentFocus?.let{getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken,0)}
 }
 fun beginCheckout(){
  if(cart.values.none{it>0})return
  if(firebaseMode()){
   if(liveMode()&&!liveReady()){notice("New booking requests are paused. Please try again later.");return}
   if(accountAuth.summary()?.name.isNullOrBlank()){notice("Complete your Firebase profile first.");accountAuth.open();return}
  }else if(!verified){verifyDemo();return}
  if(address.isBlank()){
   address=savedAddressLabel()
   addressDraft=readSavedAddress().let{if(address.isBlank())it.copy(town=explore.prefs.getString("area","").orEmpty()) else it}
   rememberAddress=address.isNotBlank()
   if(rememberAddress)bookingPin=savedAddressPin()
  }
  if(bookingName.isBlank()){
   val profile=accountAuth.summary()
   bookingName=profile?.name?.takeIf{it.isNotBlank()}?:"Demo customer"
   bookingMobile=profile?.mobile.orEmpty()
  }
  payIndex=preferredPaymentIndex();selectedUpiPackage=null
  checkoutStep=0;editFromReview=false;bookingError="";tab="Checkout";render()
 }
 private fun checkoutNext(){
  hideKeyboard()
  checkoutStep=if(editFromReview)3 else (checkoutStep+1).coerceAtMost(3)
  editFromReview=false;render()
 }
 private fun checkoutEdit(step:Int){
  checkoutStep=step;editFromReview=true;bookingError="";render()
 }
 private fun checkoutBack(){
  hideKeyboard()
  if(editFromReview){editFromReview=false;checkoutStep=3}
  else if(checkoutStep>0)checkoutStep--
  else tab="Cart"
  render()
 }
 lateinit var page:LinearLayout
 fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 fun LinearLayout.panel(horizontal:Boolean=false,box:Boolean=false):LinearLayout{
  val l=LinearLayout(context)
  l.orientation=if(horizontal)0 else 1
  l.gravity=Gravity.CENTER_VERTICAL
  if(box){
   l.background=surface(Color.WHITE,18,line)
   l.setPadding(dp(14),dp(12),dp(14),dp(12))
  }
  addView(l,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
  return l
 }
 fun LinearLayout.label(s:String,size:Int=15,bold:Boolean=false,stretch:Boolean=false):TextView{
  val v=TextView(context)
  v.text=s;v.textSize=size.toFloat();v.setTextColor(if(bold)ink else secondary)
  v.includeFontPadding=false;v.setLineSpacing(dp(2).toFloat(),1f)
  v.typeface=android.graphics.Typeface.create(if(bold)"sans-serif-medium" else "sans-serif",0)
  v.setPadding(0,dp(5),0,dp(5))
  addView(v,LinearLayout.LayoutParams(if(stretch)0 else -1,-2,if(stretch)1f else 0f))
  return v
 }
 fun LinearLayout.btn(s:String,wide:Boolean=false,action:()->Unit){
  val v=Button(context)
  val quiet=s in listOf("Refresh","Account","Demo","Cloud","Server","Back","Reschedule","View receipt","Remove","−","+","Check for updates","Continue shopping","Call customer","Preview in Google Maps","Set map coordinates","Edit address","Edit time","Edit payment","Edit cart","Add more services","Edit package","View location in Google Maps")
  val danger=s=="Cancel booking"||s=="Remove map pin"
  val fg=if(danger)Color.rgb(151,49,41) else if(quiet)green else Color.WHITE
  val bg=if(danger)Color.rgb(255,242,240) else if(quiet)Color.WHITE else green
  v.text=s;v.isAllCaps=false;v.textSize=14f;v.setTextColor(fg)
  v.typeface=android.graphics.Typeface.create("sans-serif-medium",0);v.stateListAnimator=null
  v.background=android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22006A5D),surface(bg,12,if(quiet||danger)line else null),null)
  v.minWidth=dp(44);v.minimumWidth=dp(44);v.setPadding(dp(10),0,dp(10),0)
  v.setOnClickListener{if(!busy)action()}
  addView(v,LinearLayout.LayoutParams(if(wide)0 else -2,dp(48),if(wide)1f else 0f).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
 }
 fun LinearLayout.field(h:String,s:String=""):EditText{
  val v=EditText(context);v.hint=h;v.setText(s);v.isSingleLine=true;v.setTextColor(ink);v.setHintTextColor(secondary);v.textSize=15f
  v.background=surface(Color.WHITE,12,line);v.setPadding(dp(12),dp(10),dp(12),dp(10));v.minHeight=dp(48)
  addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(6)});return v
 }
 fun LinearLayout.pick(items:List<String>,index:Int):Spinner{
  val v=Spinner(context);v.adapter=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,items)
  v.setSelection(index);addView(v,LinearLayout.LayoutParams(-1,dp(54)));return v
 }
 fun notice(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
 override fun onCreate(b:Bundle?){
  super.onCreate(b)
  tab=if(partner)"Jobs" else "Home"
  restoreCart()
  if(android.os.Build.VERSION.SDK_INT>=33)onBackInvokedDispatcher.registerOnBackInvokedCallback(0){navigateBack()}
  render()
 }
 fun navigateBack(){
  if(busy)return
  when(tab){
   "Checkout"->checkoutBack()
   "Confirmation"->{tab="Jobs";render();request()}
   else->if(partner&&tab=="Jobs")finish() else explore.back()
  }
 }
 @Deprecated("Legacy Android")
 override fun onBackPressed(){navigateBack()}
 override fun onResume(){super.onResume();updater.onResume();accountAuth.restore();handler.postDelayed(follow,15000);if(!busy&&tab in listOf("Home","Jobs"))request()}
 fun remote(path:String,q:JSONObject,identity:CloudIdentity?=cloudIdentity()):JSONObject{
  if(identity!=null)return FirebaseBookings(identity,partner,liveSelected).run(path,q)
  if(url.isBlank()){
   val res=contentResolver.call(Uri.parse("content://${packageName.substringBeforeLast('.')}.app.demo"),path,q.toString(),null)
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
  val identity=cloudIdentity()
  val usingRemote=identity!=null||url.isNotBlank()
  busy=true
  Thread{
   try{
    Log.i("Rural","Request "+path+" partner="+partner)
    val result=remote(path,q,identity)
    runOnUiThread{
     busy=false
     if(identity?.uid!=cloudIdentity()?.uid){request();return@runOnUiThread}
     if(identity!=null&&path=="state")cloudSavedAddress=result.optJSONObject("savedAddress")
     if(path=="address"&&identity!=null)notice("Address synchronized with Firebase")
     if(path=="partnerAccess"&&identity!=null)notice("Partner access request submitted. Admin approval is required.")
     if(path=="jobs"){
      lastBookingId=q.getString("id");openAdvanceAfterSave=if(liveMode()&&q.optString("paymentMethod")=="PHONEPE_ADVANCE")lastBookingId else "";openAdvancePackageAfterSave=selectedUpiPackage;selectedUpiPackage=null;pendingBookingId="";cart.clear();coupon="";bookingError="";address="";addressDraft=ServiceAddress();bookingPin=null;rememberAddress=false;bookingName="";bookingMobile="";payIndex=0;tab="Confirmation";saveCart()
      if(usingRemote)render()
     }
     if(path!="state"&&usingRemote)request()
     else if(tab!="Jobs"||result.toString()!=data.toString()||path!="state"){data=result;render()}
     if(path=="state"&&openAdvanceAfterSave.isNotBlank()){
      val id=openAdvanceAfterSave;openAdvanceAfterSave="";val app=openAdvancePackageAfterSave;openAdvancePackageAfterSave=null
      val jobs=result.optJSONArray("jobs")
      val row=if(jobs==null)null else (0 until jobs.length()).map{jobs.getJSONObject(it)}.firstOrNull{it.optString("id")==id}
      if(tab=="Confirmation"&&row!=null&&liveMode())openDirectUpi(row,app)
     }
    }
   }catch(e:Exception){
    Log.w("Rural","Failed "+path+" "+e.javaClass.simpleName)
    runOnUiThread{busy=false;if(identity?.uid!=cloudIdentity()?.uid){request();return@runOnUiThread};val message=if(identity==null&&url.isBlank()&&partner&&e is IllegalArgumentException)"Open the customer app first, then refresh" else e.message?:"Unable to refresh";if(path=="jobs"){bookingError=message;render()}else notice(message)}
   }
  }.start()
 }
 var verified=false
 var coupon=""
 private var locating:EditText?=null
 fun locate(field:EditText){
  locating=field
  val permission=android.Manifest.permission.ACCESS_COARSE_LOCATION
  if(checkSelfPermission(permission)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
   requestPermissions(arrayOf(permission),42);return
  }
  val lm=getSystemService(android.location.LocationManager::class.java)
  val source=android.location.LocationManager.NETWORK_PROVIDER
  try{
   if(!lm.isProviderEnabled(source)){notice("Location unavailable. Enter a town manually.");return}
   notice("Looking for your town…")
   val listener=object:android.location.LocationListener{
    override fun onLocationChanged(p:android.location.Location){
     lm.removeUpdates(this)
     Thread{
      @Suppress("DEPRECATION")
      val city=runCatching{android.location.Geocoder(this@Main).getFromLocation(p.latitude,p.longitude,1)?.firstOrNull()?.let{it.locality?:it.subAdminArea}}.getOrNull()
      runOnUiThread{
       if(field.isAttachedToWindow&&field===locating){
        locating=null
        if(city.isNullOrBlank())notice("Enter your town manually.") else field.setText(city)
       }
      }
     }.start()
    }
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
    override fun onProviderEnabled(provider:String){}
    override fun onProviderDisabled(provider:String){}
   }
   lm.requestLocationUpdates(source,0L,0f,listener)
   window.decorView.postDelayed({
    lm.removeUpdates(listener)
    if(field===locating&&field.isAttachedToWindow){locating=null;notice("Enter your town manually.")}
   },12000)
  }catch(e:Exception){notice("Enter your town manually.")}
 }
 override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray){
  super.onRequestPermissionsResult(code,permissions,results)
  if(code==43){
   val callback=pendingPinAction;pendingPinAction=null
   if(results.any{it==0}&&callback!=null)captureBookingPin(callback)
   else notice("Location permission not granted. Enter the address manually.")
  }else if(code==42&&results.firstOrNull()==0)locating?.takeIf{it.isAttachedToWindow}?.let{locate(it)}
  else if(code==42)notice("Enter your town manually.")
 }
 private fun directUpiAvailable()=liveMode()&&!partner&&data.optJSONObject("upiConfig")?.optBoolean("enabled")==true
 private fun advanceAvailable()=directUpiAvailable()&&data.optJSONObject("upiConfig")?.optBoolean("advanceEnabled")==true
 private fun isAdvance(j:JSONObject)=j.optString("paymentMethod")=="PHONEPE_ADVANCE"
 // Discover only apps registered for the UPI pay intent, not the full device app list.
 private fun installedUpiApps():List<Pair<String,String>> = runCatching{
  val intent=android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse("upi://pay"))
  @Suppress("DEPRECATION")
  val matches=packageManager.queryIntentActivities(intent,android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
  matches.mapNotNull{info->
   val pkg=info.activityInfo?.packageName?:return@mapNotNull null
   if(pkg==packageName)return@mapNotNull null
   pkg to info.loadLabel(packageManager).toString().replace(Regex("[\\p{Cntrl}]"),"").take(80).ifBlank{pkg}
  }.distinctBy{it.first}.sortedBy{it.second.lowercase(java.util.Locale.ROOT)}
 }.getOrDefault(emptyList())
 private fun selectedUpiName()=installedUpiApps().firstOrNull{it.first==selectedUpiPackage}?.second?: "UPI app"
 private fun openDirectUpi(j:JSONObject,appPackage:String?){
  val config=data.optJSONObject("upiConfig")?:return
  val advance=isAdvance(j)
  if(!directUpiAvailable()||j.has("upiClaim")||(if(advance)!advanceAvailable()||j.optString("status")!="OPEN" else j.optString("status")!="DONE"))return
  val vpa=if(advance)j.optString("paymentRecipient") else config.optString("vpa");val amount=j.optInt("total")
  if(!vpa.matches(Regex("[A-Za-z0-9._-]{2,100}@[A-Za-z0-9.-]{2,50}"))||amount<=0){notice("UPI recipient unavailable");return}
  val uri=Uri.Builder().scheme("upi").authority("pay").appendQueryParameter("pa",vpa).appendQueryParameter("pn","Rural Company").appendQueryParameter("am",amount.toString()+".00").appendQueryParameter("cu","INR").appendQueryParameter("tr",j.getString("id")).appendQueryParameter("tn","Rural Company service "+j.getString("id").take(8)).build()
  AlertDialog.Builder(this).setTitle("Pay ₹"+amount+" by UPI").setMessage("This sends real money to "+vpa+". "+(if(advance)"This is an advance for a real booking request. A visit is not confirmed until a partner accepts. Refunds require administrator assistance." else "Pay only if a real service was delivered and the amount matches your agreed invoice.")+" If you already paid, do not pay again; submit the transaction reference instead. Verify the recipient and amount in your UPI app.").setNegativeButton("Cancel",null).setPositiveButton("Open payment app"){_,_->
   val intent=android.content.Intent(android.content.Intent.ACTION_VIEW,uri)
   if(appPackage!=null)intent.setPackage(appPackage)
   try{startActivity(if(appPackage!=null)intent else android.content.Intent.createChooser(intent,"Pay with UPI"))}
   catch(e:android.content.ActivityNotFoundException){notice("Selected UPI app unavailable. Choose another UPI app from your booking.")}
   catch(e:SecurityException){notice("Unable to launch the selected UPI app. Choose another from your booking.")}
  }.show()
 }
 private fun LinearLayout.directUpiCard(j:JSONObject){
  val advance=isAdvance(j)
  if(!advance&&j.optString("paymentMethod")!="DIRECT_UPI")return
  if(!advance&&j.optString("status")!="DONE"){label("UPI payable after completed service",13);return}
  val claim=j.optJSONObject("upiClaim")
  if(claim!=null){label(if(claim.optString("status")=="VERIFIED")"Payment manually verified" else "Payment reference submitted · awaiting bank verification",14,true);if(advance&&j.optString("status")=="CANCELLED")label("Contact the administrator for refund reconciliation. No automatic refund.",13);return}
  if(advance){
   label("Advance · ₹"+j.optInt("total"),18,true)
   label("Bank verification required before partner acceptance. Do not pay twice. If cancelled, contact the administrator for a refund.",13)
   if(advanceAvailable()&&j.optString("status")=="OPEN"){
    installedUpiApps().forEach{(pkg,name)->btn("Pay with "+name){openDirectUpi(j,pkg)}}
    btn("Choose another UPI app"){openDirectUpi(j,null)}
   }
  }else{
   if(!directUpiAvailable()){label("Direct UPI unavailable. Contact the administrator before paying.",14);return}
   label("Pay after service · ₹"+j.optInt("total"),18,true)
   label("Real UPI transfer only for an actual completed service. Payment is not automatic or verified by the app.",13)
   installedUpiApps().forEach{(pkg,name)->btn("Pay with "+name){openDirectUpi(j,pkg)}}
   btn("Choose another UPI app"){openDirectUpi(j,null)}
  }
  btn("Submit payment reference"){
   val form=LinearLayout(this@Main).apply{orientation=1;setPadding(dp(18),dp(8),dp(18),dp(8))}
   form.label("Enter the 12-digit reference from your successful bank transfer, not a PIN or OTP.",14)
   val ref=form.field("12-digit UPI transaction reference").apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER;filters=arrayOf(InputFilter.LengthFilter(12))}
   val dialog=AlertDialog.Builder(this@Main).setTitle("Submit payment reference").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Submit",null).create()
   dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
    val value=ref.text.toString().trim()
    if(!value.matches(Regex("[0-9]{12}")))notice("Enter the 12-digit transaction reference")
    else{dialog.dismiss();request("upiClaim",JSONObject().put("id",j.getString("id")).put("reference",value))}
   }}
   dialog.show()
  }
 }
 private fun paymentLabel(j:JSONObject):String{
  if(liveMode()&&j.optString("paymentMethod")=="CASH")return "Cash · not electronically verified"
  if(isAdvance(j)&&liveMode())return when(j.optJSONObject("upiClaim")?.optString("status")){"VERIFIED"->"UPI advance · bank verified";"PENDING"->"UPI advance · pending bank check";else->"UPI advance · unpaid / unverified"}
  if(j.optString("paymentMethod")=="DIRECT_UPI"&&!liveMode())return "Legacy test booking · contact support"
  if(j.optString("paymentMethod")=="DIRECT_UPI")return if(j.optJSONObject("upiClaim")?.optString("status")=="VERIFIED")"UPI · verified" else "UPI · due / unverified"
  val i=paymentKeys.indexOf(j.optString("paymentMethod"))
  return if(i>=0)paymentMethods[i]+Demo.paymentStatus(j.optString("payment")) else j.optString("payment")
 }
 private fun openMap(addr:String,pin:Pair<Double,Double>?,directions:Boolean){
  if(addr.isBlank()&&pin==null){notice("Enter the service address first");return}
  try{startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse(Demo.mapUrl(addr,pin,directions))))}
  catch(e:android.content.ActivityNotFoundException){notice("Install Google Maps or a browser to open the location.")}
 }
 private fun captureBookingPin(onPin:(Pair<Double,Double>)->Unit={pin->if(tab=="Checkout"&&checkoutStep==0&&!isFinishing){bookingPin=pin;notice("Location captured. Check the pin on Google Maps.");render()}}){
  if(locatingBooking)return
  val fine=android.Manifest.permission.ACCESS_FINE_LOCATION
  val coarse=android.Manifest.permission.ACCESS_COARSE_LOCATION
  if(checkSelfPermission(fine)!=0&&checkSelfPermission(coarse)!=0){
   pendingPinAction=onPin;requestPermissions(arrayOf(fine,coarse),43);return
  }
  val lm=getSystemService(android.location.LocationManager::class.java)
  val providers=listOf(android.location.LocationManager.GPS_PROVIDER,android.location.LocationManager.NETWORK_PROVIDER).filter{runCatching{lm.isProviderEnabled(it)}.getOrDefault(false)}
  if(providers.isEmpty()){notice("Turn on device location or enter the address manually.");return}
  locatingBooking=true
  val attempt=++locationAttempt
  notice("Locating the service address…")
  val listener=object:android.location.LocationListener{
   override fun onLocationChanged(p:android.location.Location){
    if(!locatingBooking||attempt!=locationAttempt)return
    if(android.os.SystemClock.elapsedRealtimeNanos()-p.elapsedRealtimeNanos>120_000_000_000L)return
    locatingBooking=false;lm.removeUpdates(this)
    if(!isFinishing&&!isDestroyed)onPin(p.latitude to p.longitude)
   }
   override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
   override fun onProviderEnabled(provider:String){}
   override fun onProviderDisabled(provider:String){}
  }
  var active=false
  for(provider in providers){try{lm.requestLocationUpdates(provider,0L,0f,listener);active=true}catch(_:Exception){}}
  if(!active){locatingBooking=false;notice("Could not get location. Enter the address manually.");return}
  window.decorView.postDelayed({
   if(locatingBooking&&attempt==locationAttempt){locatingBooking=false;lm.removeUpdates(listener);notice("Location timed out. Try again or use your written address.")}
  },15000)
 }
 private fun saveServiceAddress(){
  if(firebaseMode()){
   if(!rememberAddress||!liveMode())return // Test addresses must not overwrite the shared live account address.
   val row=JSONObject().put("house",addressDraft.house.trim()).put("town",addressDraft.town.trim()).put("landmark",addressDraft.landmark.trim()).put("postal",addressDraft.postal.trim()).put("address",address)
   bookingPin?.let{row.put("latitude",it.first).put("longitude",it.second)}
   request("address",row);return
  }
  val editor=checkoutPrefs.edit()
  if(rememberAddress){
   editor.putString("savedAddress",address).putString("savedHouse",addressDraft.house.trim()).putString("savedTown",addressDraft.town.trim()).putString("savedLandmark",addressDraft.landmark.trim()).putString("savedPostal",addressDraft.postal.trim())
   val pin=bookingPin
   if(pin!=null){editor.putString("savedLat",pin.first.toString()).putString("savedLng",pin.second.toString())}
   else editor.remove("savedLat").remove("savedLng")
  }else editor.remove("savedAddress").remove("savedLat").remove("savedLng").remove("savedHouse").remove("savedTown").remove("savedLandmark").remove("savedPostal")
  editor.apply()
 }
 fun savedAddressLabel()=if(firebaseMode())cloudSavedAddress?.optString("address").orEmpty() else checkoutPrefs.getString("savedAddress","").orEmpty()
 private fun readSavedAddress()=if(firebaseMode())ServiceAddress(cloudSavedAddress?.optString("house").orEmpty(),cloudSavedAddress?.optString("town").orEmpty(),cloudSavedAddress?.optString("landmark").orEmpty(),cloudSavedAddress?.optString("postal").orEmpty()) else ServiceAddress(
  checkoutPrefs.getString("savedHouse",savedAddressLabel()).orEmpty(),
  checkoutPrefs.getString("savedTown","").orEmpty(),
  checkoutPrefs.getString("savedLandmark","").orEmpty(),
  checkoutPrefs.getString("savedPostal","").orEmpty()
 )
 private fun LinearLayout.addressInputs(initial:ServiceAddress,onChange:(ServiceAddress)->Unit){
  var draft=initial
  fun input(title:String,hint:String,value:String,change:(String)->Unit,postal:Boolean=false){
   label(title,14,true)
   val v=field(hint,value).apply{
    contentDescription=hint
    if(postal){inputType=android.text.InputType.TYPE_CLASS_NUMBER;filters=arrayOf(InputFilter.LengthFilter(6))}
   }
   v.addTextChangedListener(object:TextWatcher{
    override fun beforeTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){}
    override fun afterTextChanged(s:Editable?){}
    override fun onTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){change(s.toString());onChange(draft)}
   })
  }
  input("House / flat and street","House and street",draft.house,{draft=draft.copy(house=it)})
  input("Village, town or city","Town or city",draft.town,{draft=draft.copy(town=it)})
  input("Landmark (optional)","Nearby landmark",draft.landmark,{draft=draft.copy(landmark=it)})
  input("PIN code","6-digit PIN code",draft.postal,{draft=draft.copy(postal=it)},true)
 }

 private fun savedAddressPin()=if(firebaseMode())cloudSavedAddress?.let{Demo.pin(it)} else Demo.pin(JSONObject().put("latitude",checkoutPrefs.getString("savedLat",null)?.toDoubleOrNull()).put("longitude",checkoutPrefs.getString("savedLng",null)?.toDoubleOrNull()))
 private fun allowedPayment(i:Int)=i in paymentKeys.indices && Demo.allowedPayment(paymentKeys[i],liveMode(),directUpiAvailable(),advanceAvailable())
 // A test checkout is a separate cloud booking, never a live request with a mock payment.
 private fun switchCheckoutToTest(){
  if(!liveMode()||busy)return
  if(accountAuth.summary()?.name.isNullOrBlank()){notice("Complete your Firebase profile first.");accountAuth.open();return}
  if(pendingBookingId.isNotBlank()){notice("Check My bookings before changing mode after a booking attempt.");return}
  AlertDialog.Builder(this).setTitle("Switch to cloud test bookings?")
   .setMessage("UPI, cards, wallets and net banking are simulated. No money or real service is involved. Your cart is kept; enter sample address and contact details again. Rural Partner must also use Cloud test bookings.")
   .setNegativeButton("Stay live",null).setPositiveButton("Switch to test"){_,_->
    if(!liveMode()||busy)return@setPositiveButton
    liveSelected=false;payIndex=0;selectedUpiPackage=null;bookingFilter=0;pendingBookingId="";bookingError=""
    address="";addressDraft=ServiceAddress();bookingPin=null;bookingName="Demo customer";bookingMobile="";rememberAddress=false
    data=Demo.initial();cloudSavedAddress=null;checkoutStep=0;editFromReview=false;tab="Checkout";render();request()
   }.show()
 }
 private fun preferredPaymentIndex()=paymentKeys.indexOf(checkoutPrefs.getString("preferredPayment","CASH").orEmpty()).takeIf{it in 0 until paymentKeys.lastIndex&&allowedPayment(it)}?:0
 fun preferredPaymentLabel()=paymentMethods[preferredPaymentIndex()]
 fun managePaymentMethods(){
  var selected=preferredPaymentIndex()
  AlertDialog.Builder(this).setTitle("Manage payment methods")
   .setSingleChoiceItems(paymentMethods.indices.filter{it!=paymentMethods.lastIndex&&allowedPayment(it)}.map{paymentMethods[it]}.toTypedArray(),paymentMethods.indices.filter{it!=paymentMethods.lastIndex&&allowedPayment(it)}.indexOf(selected)){_,which->selected=paymentMethods.indices.filter{it!=paymentMethods.lastIndex&&allowedPayment(it)}[which]}
   .setPositiveButton("Save preference"){_,_->
    checkoutPrefs.edit().putString("preferredPayment",paymentKeys[selected]).apply()
    payIndex=selected;selectedUpiPackage=null;notice("Payment preference saved. No payment details stored.");render()
   }.setNegativeButton("Cancel",null).show()
 }
 fun manageAddresses(){
  val saved=savedAddressLabel();val pin=savedAddressPin()
  val wrap=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(12),dp(20),dp(12))}
  wrap.label(if(firebaseMode())"Save one service address to your private Firebase account." else "Save one service address on this phone. Use sample data for test bookings.",14)
  var draft=readSavedAddress().let{if(saved.isBlank())it.copy(town=explore.prefs.getString("area","").orEmpty()) else it}
  wrap.addressInputs(draft){draft=it}
  wrap.label("Map coordinates (optional)",14,true)
  val coordinateType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
  val lat=wrap.field("Latitude",pin?.first?.toString().orEmpty()).apply{inputType=coordinateType}
  val lng=wrap.field("Longitude",pin?.second?.toString().orEmpty()).apply{inputType=coordinateType}
  fun enteredPin()=Demo.pin(JSONObject().put("latitude",lat.text.toString().trim()).put("longitude",lng.text.toString().trim()))
  fun validPin()=(lat.text.isNullOrBlank()&&lng.text.isNullOrBlank())||enteredPin()!=null
  wrap.btn("Use current GPS location"){
   hideKeyboard();captureBookingPin{p->if(lat.isAttachedToWindow){lat.setText(p.first.toString());lng.setText(p.second.toString());notice("Location captured. Preview in Maps before saving.")}}
  }
  wrap.btn("Preview in Google Maps"){
   if(!validPin())notice("Enter valid coordinates or leave both blank")
   else openMap(draft.formatted(),enteredPin(),false)
  }
  val scroll=ScrollView(this).apply{addView(wrap)}
  val dialog=AlertDialog.Builder(this).setTitle("Manage addresses").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Save address",null).apply{
   if(saved.isNotBlank())setNeutralButton("Remove saved address",null)
  }.create()
  dialog.setOnShowListener{
   dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
    val value=runCatching{draft.validated()}.getOrElse{notice(it.message?:"Check the service address");return@setOnClickListener}
    if(!validPin())notice("Enter valid coordinates or leave both blank")
    else{address=value;addressDraft=draft;bookingPin=enteredPin();rememberAddress=true;saveServiceAddress();dialog.dismiss();if(!firebaseMode())notice("Address saved on this phone");render()}
   }
   if(saved.isNotBlank())dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener{
    AlertDialog.Builder(this).setTitle("Remove saved address?").setMessage("This does not change existing bookings.").setNegativeButton("Cancel",null).setPositiveButton("Remove"){_,_->
     address="";addressDraft=ServiceAddress();bookingPin=null;rememberAddress=false;if(firebaseMode())request("address",JSONObject().put("remove",true)) else saveServiceAddress();dialog.dismiss();render()
    }.show()
   }
  }
  dialog.show()
 }
 fun verifyDemo(){
  val mobile=EditText(this).apply{inputType=android.text.InputType.TYPE_CLASS_PHONE;setText("9000000000")}
  AlertDialog.Builder(this).setTitle("Demo mobile number").setMessage("Use the sample number. No SMS will be sent and no account will be created.")
   .setView(mobile).setNegativeButton("Cancel",null).setPositiveButton("Get test code"){_,_->
    if(!mobile.text.toString().matches(Regex("[6-9][0-9]{9}"))){notice("Use a 10-digit sample number");return@setPositiveButton}
    val code=java.security.SecureRandom().nextInt(900000)+100000
    val input=EditText(this).apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER;hint="Six-digit test code"}
    val start=android.os.SystemClock.elapsedRealtime()
    AlertDialog.Builder(this).setTitle("Verify demo code").setMessage("Test code: $code\nExpires in 2 minutes.").setView(input)
     .setNegativeButton("Cancel",null).setPositiveButton("Verify"){_,_->
      if(android.os.SystemClock.elapsedRealtime()-start<120000&&input.text.toString()==code.toString()){
       verified=true;beginCheckout()
      }else notice("Incorrect or expired. Request a new test code.")
     }.show()
   }.show()
 }
 private val handler=android.os.Handler(android.os.Looper.getMainLooper())
 private val follow=object:Runnable{
  override fun run(){
   if(tab=="Jobs"&&!busy)request()
   handler.postDelayed(this,15000)
  }
 }
 override fun onPause(){handler.removeCallbacks(follow);super.onPause()}
 fun render(){
  saveCart()
  val root=LinearLayout(this);root.orientation=1
  val home=tab=="Home"
  val custom=!partner&&tab !in listOf("Cart","Jobs","Connect","Checkout","Confirmation","Admin")
  root.setBackgroundColor(if(home)explore.navy else if(custom)Color.WHITE else cream)
  val x=if(partner)dp(16) else 0
  val y=if(partner)dp(10) else 0
  @Suppress("DEPRECATION")
  if(android.os.Build.VERSION.SDK_INT<35)window.statusBarColor=explore.navy
  root.setPadding(x,y,x,y)
  if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener{v,w->
   val bars=w.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
   v.setPadding(x+bars.left,y+bars.top,x+bars.right,y+bars.bottom);w
  }
  if(partner)root.panel(true,true).apply{
   label("Rural Partner",20,true,true)
   btn("Account"){accountAuth.open()}
   btn(if(liveMode())"Live" else if(firebaseMode())"Cloud" else if(url=="")"Demo" else "Server"){tab="Connect";render()}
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
    "Ac"->explore.acPage(page)
    "AcOptions"->explore.acOptionPage(page)
    "Electrical"->explore.electricalPage(page)
    "RepairTrade"->explore.repairPage(page)
    "Account"->explore.account(page)
    else->explore.browse(page)
   }
  }else with(page){
   if(!partner)setPadding(dp(16),dp(12),dp(16),dp(12))
   label(if(liveMode())if(liveReady())"Live booking requests · pay after service" else "Live services · new bookings paused" else if(firebaseMode())"Cloud test bookings · no real payment or dispatch" else if(url.isBlank())"On-device demo  •  Use sample data only" else "Test server",12).apply{
    background=surface(mint,10);setTextColor(green);setPadding(dp(10),dp(8),dp(10),dp(8))
   }
   when(tab){
    "Admin"->adminScreen()
    "Connect"->{
     label("Booking connection",26,true)
     label(bookingModeLabel(),18,true)
     if(accountAuth.cloudIdentity()!=null){btn("Use live bookings"){confirmLiveMode()};btn("Use cloud test bookings"){selectLocalMode(false,false)}}
     else btn("Sign in for cloud bookings"){accountAuth.open()}
     btn("Use local demo on this phone"){selectLocalMode(true)}
     label("Optional development server",16,true)
     label("Leave blank for two apps on this phone. Server mode needs a shared HTTPS address and your role key. Settings last for this session.")
     val host=field("HTTPS server",url)
     val token=field("Role key",key);token.inputType=129
     btn("Apply"){
      val u=host.text.toString().trim().trimEnd('/')
      if(u!=""&&!u.startsWith("https://"))notice("Use HTTPS")
      else{url=u;key=token.text.toString();localOverride=u.isBlank();accountSessionChanged();verified=false;coupon="";cart.clear();data=Demo.initial();tab=if(partner)"Jobs" else "Home";render();request()}
     }
    }
    "Jobs"->{
     panel(true).apply{label(if(partner)"Work queue" else "My bookings",24,true,true);btn("Refresh"){request()}}
     label(if(partner)"Status updates every 15 seconds" else "Bookings update automatically",12)
     if(firebaseMode()){
      btn(if(liveMode())"Switch to cloud test bookings" else "Switch to live bookings"){if(liveMode())selectLocalMode(false,false) else confirmLiveMode()}
      if(!liveMode())label("Test bookings only. Do not collect money or visit the address.",13,true)
     }
     val activeStatuses=listOf("OPEN","ACCEPTED","STARTED")
     val all=(0 until jobs.length()).map{jobs.getJSONObject(it)}
     val activeCount=all.count{it.optString("status") in activeStatuses}
     if(all.isNotEmpty())panel(true).apply{
      listOf("All" to all.size,"Active" to activeCount,"Past" to (all.size-activeCount)).forEachIndexed{i,(name,count)->
       val selected=bookingFilter==i
       val chip=TextView(this@Main).apply{
        text="$name ($count)";textSize=14f;gravity=Gravity.CENTER;setTextColor(if(selected)Color.WHITE else green)
        typeface=android.graphics.Typeface.create("sans-serif-medium",0);background=surface(if(selected)green else Color.WHITE,12,if(selected)null else line)
        setOnClickListener{bookingFilter=i;render()}
       }
       addView(chip,LinearLayout.LayoutParams(0,dp(44),1f).apply{setMargins(dp(2),0,dp(2),0)})
      }
     }
     if(partner&&!firebaseMode()&&url.isBlank())btn("Sign in for cloud jobs"){accountAuth.open()}
     if(partner&&firebaseMode()&&!data.optBoolean("partnerApproved")){
      panel(box=true).apply{
       label("Partner approval required",20,true)
       label("An administrator must approve your Firebase partner account before cloud jobs become visible.",14)
       label("Partner ID: "+(cloudIdentity()?.uid?:""),13)
       btn("Copy partner ID"){cloudIdentity()?.uid?.let{getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Partner ID",it));notice("Partner ID copied")}}
       if(data.optBoolean("partnerRejected"))label("Application rejected. Contact your administrator to reconsider.",15,true)
       else if(!data.optBoolean("partnerRequested"))btn("Request partner access"){request("partnerAccess")}
       else label("Access request pending approval",15,true)
      }
     }
     if(partner){
      val active=(0 until jobs.length()).count{jobs.getJSONObject(it).optString("status") in listOf("OPEN","ACCEPTED","STARTED")}
      label(if(active==0)"No active visits. New requests appear here." else "$active active booking"+(if(active==1)"" else "s"),15,true)
      label("Accept a request to reveal the customer and open directions.",13)
     }
     if(jobs.length()==0)label(if(partner&&firebaseMode())"New cloud requests appear here after partner approval." else if(partner)"Install the customer app on this phone and book a service, then refresh." else "Your first booking will appear here.")
     val ordered=all.asReversed().filter{when(bookingFilter){1->it.optString("status") in activeStatuses;2->it.optString("status") !in activeStatuses;else->true}}.let{entries->
      if(partner)entries.sortedBy{when(it.optString("status")){"STARTED"->0;"ACCEPTED"->1;"OPEN"->2;else->3}} else entries
     }
     if(all.isNotEmpty()&&ordered.isEmpty())panel(box=true).apply{label(if(bookingFilter==1)"No active bookings" else "No past bookings",18,true);label("Use the All filter to see other bookings.",13)}
     for(j in ordered){
      val status=j.getString("status")
      panel(box=true).apply{
       val statusName=mapOf("OPEN" to (if(liveMode())"Pending assignment" else "Awaiting partner"),"ACCEPTED" to "Accepted","STARTED" to "In progress","DONE" to "Completed","CANCELLED" to "Cancelled")[status]?:status
       val statusColor=when(status){"OPEN"->Color.rgb(125,83,20);"CANCELLED"->Color.rgb(151,49,41);"STARTED"->Color.rgb(34,79,137);else->green}
       val statusBg=when(status){"OPEN"->Color.rgb(255,245,222);"CANCELLED"->Color.rgb(255,239,236);"STARTED"->Color.rgb(232,240,255);else->mint}
       panel(true).apply{
        label(statusName,13,true).apply{setTextColor(statusColor);background=surface(statusBg,9);setPadding(dp(10),dp(7),dp(10),dp(7));layoutParams.width=-2}
        label(j.getString("slot").replace("T","  "),12,false,true).apply{gravity=Gravity.END;setPadding(dp(5),0,0,0)}
       }
       label(j.getString("items"),19,true)
       if(partner&&status in listOf("ACCEPTED","STARTED","DONE")){
        val name=j.optString("customerName","").takeIf{it.isNotBlank()&&it!="null"}
        if(partner){
         panel(box=true).apply{
          background=surface(mint,14)
          label("Customer details",15,true)
          label("Booked by: "+(name?:"Not recorded (older booking)"),18,true)
          val phone=j.optString("customerMobile","").takeIf{it.isNotBlank()&&it!="null"}
          if(status in listOf("ACCEPTED","STARTED")&&!j.optBoolean("noCall")&&phone!=null){
           label("Contact: "+phone,15)
           btn("Call customer"){try{startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL,Uri.parse("tel:"+phone)))}catch(e:android.content.ActivityNotFoundException){notice("Phone dialler is unavailable.")}}
          }else if(status in listOf("ACCEPTED","STARTED")&&j.optBoolean("noCall"))label("Customer requests no call before arrival.",13)
          else if(status in listOf("ACCEPTED","STARTED"))label("No contact number provided",13)
          label("Service address",14,true);label(j.optString("address"),17)
          label(if(Demo.pin(j)!=null)"Customer map pin available" else "Written address only · check destination in Maps.",13)
          if(status in listOf("ACCEPTED","STARTED")){
           with(explore){action("Navigate with Google Maps"){openMap(j.optString("address"),Demo.pin(j),true)}}
          }else if(status=="DONE")btn("View location in Google Maps"){openMap(j.optString("address"),Demo.pin(j),false)}
         }
        }
       }else if(partner)label("Customer name and address available after acceptance",13)
       panel(box=true).apply{label("₹"+j.getInt("total"),20,true);label(paymentLabel(j),14)}
       label("Reference: "+j.getString("id").take(8),12)
       if(partner||status in listOf("OPEN","ACCEPTED","STARTED"))label(when(status){"OPEN"->if(liveMode())"Awaiting partner assignment · visit not confirmed" else "Waiting for a partner to accept";"ACCEPTED"->"Partner assigned · visit scheduled";"STARTED"->"Work started";"DONE"->"Service complete";"CANCELLED"->"Booking cancelled";else->status},14)
       if(partner&&j.optBoolean("noCall"))label("Preference: avoid calling before arrival",13)
       val next=if(partner&&isAdvance(j)&&j.optJSONObject("upiClaim")?.optString("status")!="VERIFIED")null else if(partner)mapOf("OPEN" to "ACCEPTED","ACCEPTED" to "STARTED","STARTED" to "DONE")[status] else if(status in listOf("OPEN","ACCEPTED"))"CANCELLED" else null
       if(!partner&&status in listOf("OPEN","ACCEPTED"))btn("Reschedule"){
        val wrap=LinearLayout(this@Main).apply{orientation=1;setPadding(dp(16),0,dp(16),0)}
        val day=wrap.pick(dates(),dates().indexOf(j.getString("slot").substringBefore("T")).coerceAtLeast(0))
        val time=wrap.pick(times,times.indexOf(j.getString("slot").substringAfter("T")).coerceAtLeast(0))
        AlertDialog.Builder(this@Main).setTitle("Choose a new visit time").setView(wrap).setNegativeButton("Back",null)
         .setPositiveButton("Save"){_,_->request("jobs/"+j.getString("id")+"/RESCHEDULE",JSONObject().put("slot",dates()[day.selectedItemPosition]+"T"+times[time.selectedItemPosition]))}.show()
       }
       if(!partner&&liveMode())directUpiCard(j)
       if(!partner&&status=="DONE"){
        btn("View receipt"){
         AlertDialog.Builder(this@Main).setTitle(if(liveMode())"Service summary (not proof of payment)" else "Test service receipt").setMessage(j.getString("items")+"\nReference: "+j.getString("id").take(8)+"\nTotal: ₹"+j.getInt("total")+"\nPayment: "+(if(liveMode())paymentLabel(j) else j.getString("payment"))+"\nNot a tax invoice.").setPositiveButton("Close",null).show()
        }
        if(j.optInt("rating") in 1..5)label("Your rating: "+j.optInt("rating")+" / 5",14)
        else btn("Rate service"){
         AlertDialog.Builder(this@Main).setTitle(if(liveMode())"Rate your completed service" else "Rate the completed test service").setItems(arrayOf("1 star","2 stars","3 stars","4 stars","5 stars")){_,which->
          request("jobs/"+j.getString("id")+"/RATE",JSONObject().put("rating",which+1))
         }.setNegativeButton("Back",null).show()
        }
       }
       if(next!=null)btn(mapOf("ACCEPTED" to "Accept job","STARTED" to "Start work","DONE" to "Complete","CANCELLED" to "Cancel booking").getValue(next)){
        AlertDialog.Builder(this@Main).setMessage(when(next){"ACCEPTED"->"Accept this booking?";"STARTED"->"Confirm work has started?";"DONE"->"Mark this service as completed?";else->if(isAdvance(j))"Cancel this booking? If you paid, contact the administrator for a manual refund. No automatic refund." else "Cancel this booking?"}).setPositiveButton("Confirm"){_,_->request("jobs/"+j.getString("id")+"/"+next)}.setNegativeButton("Back",null).show()
       }
      }
     }
    }
    "Cart"->{
     label("Your cart",26,true)
     val cards=panel()
      val grouped=list.filter{(cart[it.getInt("id")]?:0)>0}.groupBy{spec(it.getInt("id"))?.parent?:it.getInt("id")}
      grouped.forEach{(family,items)->
       cards.label(if(family==3)"Electrician" else if(family==4)"Plumber" else if(family==8)"Carpenter" else spec(family)?.name?: "Services",19,true)
       items.forEach{s->
       val id=s.getInt("id");val n=cart[id]?:0
       if(n>0){
        cards.panel(true,true).apply{
         with(explore){pic(serviceImage(id),52,52,12);gap(9)}
         label(s.getString("name")+"\n₹"+(s.getInt("price")*n),15,true,true)
         if(explore.isAc(id)){
          panel().apply{
           btn("Edit package"){explore.editAc(id)}
           btn("Remove"){cart.remove(id);render()}
          }.layoutParams=LinearLayout.LayoutParams(-2,-2)
         }else{
          if(n>0){btn("−"){cart[id]=n-1;render()};label("  "+n+"  ",16,true).layoutParams.width=-2}
          if(n<9)btn(if(n==0)"Add" else "+"){cart[id]=n+1;render()}
         }
        }
       }
      }
           cards.btn("Add more services"){explore.open(family)}
      }
     if(cards.childCount==0)cards.label("Add a service from Home.")
     if(total>0){
      val discount=if(coupon=="RURAL10")minOf(200,total/10) else 0
      val due=total-discount+DEMO_FEE
      panel(box=true).apply{
       label("Payment summary",18,true)
       grouped.forEach{(family,items)->label((if(family==3)"Electrician" else if(family==4)"Plumber" else if(family==8)"Carpenter" else spec(family)?.name?:"Services")+"    ₹"+items.sumOf{(cart[it.getInt("id")]?:0)*it.getInt("price")})}
       panel(true).apply{label("Services",14,false,true);label("₹"+total,15,true).layoutParams.width=-2}
       panel(true).apply{label(if(liveMode())"Booking fee" else "Demo booking fee",14,false,true);label("₹"+DEMO_FEE,15,true).layoutParams.width=-2}
       if(discount>0)panel(true).apply{label("RURAL10 discount",14,false,true);label("−₹"+discount,15,true).apply{layoutParams.width=-2;setTextColor(green)}}
       addView(View(this@Main).apply{setBackgroundColor(line)},LinearLayout.LayoutParams(-1,dp(1)))
       panel(true).apply{label(if(liveMode())"Estimated total" else "Total",19,true,true);label("₹"+due,24,true).layoutParams.width=-2}
       with(explore){txt(if(coupon=="")"Apply RURAL10  ·  10% off up to ₹200" else "Remove coupon",14,teal,true).apply{
        pad(0,12);tap{coupon=if(coupon=="")"RURAL10" else "";render()}
       }}

      }
      panel(box=true).apply{label("Service address",18,true);label(savedAddressLabel().ifBlank{"No saved service address yet"},14);btn(if(savedAddressLabel().isBlank())"Add service address" else "Change service address"){manageAddresses()}}
      val pref=CheckBox(this@Main).apply{text="Avoid calling before arrival";isChecked=noCall;setOnCheckedChangeListener{_,checked->noCall=checked;saveCart()}}
      addView(pref)
      if(!firebaseMode()&&url.isBlank()&&accountAuth.cloudIdentity()==null)btn("Sign in for cloud booking"){accountAuth.open()}
      if(liveMode())btn("Try online payments in test mode"){switchCheckoutToTest()}
      label(if(liveMode())"Next: address, requested appointment and payment after service." else "Next: address, appointment, payment method and review. No actual payment or SMS.",14)
      label(if(liveMode())"Your visit is not confirmed until a partner accepts. Cancel from Bookings before work starts." else "Cancellation: cancel from Bookings before a partner accepts.",14)
     }else{
      with(explore){action("Browse services"){group=-1;term="";go("Services")}}
     }
    }
    "Checkout"->{
     if(total<=0){label("Your cart is empty",22,true);btn("Browse services"){tab="Services";render()}}
     else{
      val headers=listOf("Service address","Schedule your visit","Payment method","Review booking")
      val discount=if(coupon=="RURAL10")minOf(200,total/10) else 0
      val due=total-discount+DEMO_FEE
      panel(true).apply{btn("Back"){checkoutBack()};label(headers[checkoutStep],22,true,true)}
      val shownStep=checkoutStep+1
      label("Step $shownStep of 4",14,true)
      panel(true).apply{
       listOf("Address","Schedule","Payment","Review").forEachIndexed{i,title->
        val step=LinearLayout(this@Main).apply{orientation=1;gravity=Gravity.CENTER}
        addView(step,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),0,dp(2),0)})
        step.addView(View(this@Main).apply{background=surface(if(i<=checkoutStep)green else line,3)},LinearLayout.LayoutParams(-1,dp(5)))
        step.label(title,11,i==checkoutStep).apply{gravity=Gravity.CENTER;setTextColor(if(i<=checkoutStep)green else secondary)}
       }
      }
      when(checkoutStep){
       0->{
        label("Where should the professional visit?",18,true)
        label(if(liveMode())"Enter your complete service address and contact number." else "Enter the complete service address below. Use sample details for test bookings.",14)
        panel(box=true).apply{addressInputs(addressDraft){addressDraft=it;address=it.formatted()}}
        panel(box=true).apply{
         label("Booking contact",18,true)
         label("These details will be shared with the accepting partner. Mobile numbers are not SMS-verified.",13)
         val who=field("Customer name",bookingName)
         val phone=field("Contact mobile (optional)",bookingMobile).apply{inputType=android.text.InputType.TYPE_CLASS_PHONE}
         fun watch(v:EditText,update:(String)->Unit){
          v.addTextChangedListener(object:TextWatcher{
           override fun beforeTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){}
           override fun afterTextChanged(s:Editable?){}
           override fun onTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){update(s.toString())}
          })
         }
         watch(who){bookingName=it};watch(phone){bookingMobile=it}
         accountAuth.summary()?.let{profile->
          if(profile.name.isNotBlank())btn("Use my profile contact"){who.setText(profile.name);phone.setText(profile.mobile)}
         }
        }
        panel(box=true).apply{
         label("Map location (optional)",18,true)
         label("A selected pin is shared with the accepting partner. Use GPS only when you are at the service location. Check the destination on Maps.",13)
         btn("Use current GPS location"){hideKeyboard();captureBookingPin()}
         label(if(bookingPin==null)"No GPS pin selected" else "Map pin attached · check the destination",14,true)
         btn("Set map coordinates"){
          val wrap=LinearLayout(this@Main).apply{orientation=1;setPadding(dp(18),0,dp(18),0)}
          val lat=wrap.field("Latitude",bookingPin?.first?.toString().orEmpty()).apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED}
          val lng=wrap.field("Longitude",bookingPin?.second?.toString().orEmpty()).apply{inputType=lat.inputType}
          val dialog=AlertDialog.Builder(this@Main).setTitle("Enter Google Maps coordinates").setMessage("Use the latitude and longitude of the service address.").setView(wrap).setNegativeButton("Cancel",null).setPositiveButton("Set pin",null).create()
          dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
           val pin=Demo.pin(JSONObject().put("latitude",lat.text.toString().trim()).put("longitude",lng.text.toString().trim()))
           if(pin==null)notice("Enter valid latitude and longitude")else{bookingPin=pin;dialog.dismiss();render()}
          }}
          dialog.show()
         }
         btn("Preview in Google Maps"){openMap(address,bookingPin,false)}
         if(bookingPin!=null)btn("Remove map pin"){bookingPin=null;render()}
        }
        if(!firebaseMode()||liveMode())addView(CheckBox(this@Main).apply{text=if(firebaseMode())"Save address to my Firebase account" else "Remember this address on this phone";isChecked=rememberAddress;setOnCheckedChangeListener{_,checked->rememberAddress=checked}})
        root.panel(box=true).apply{with(explore){action(if(editFromReview)"Save address" else "Continue to schedule"){
         address=runCatching{addressDraft.validated()}.getOrElse{notice(it.message?:"Check the address");return@action}
         val details=runCatching{Demo.bookingContact(bookingName,bookingMobile)}.getOrElse{notice(it.message?:"Check booking contact");return@action}
         bookingName=details.first;bookingMobile=details.second;saveServiceAddress();checkoutNext()
        }}}
       }
       1->{
        val days=dates()
        val occupied=(0 until jobs.length()).map{jobs.getJSONObject(it)}.filter{it.optString("status")!="CANCELLED"}.map{it.optString("slot")}.toSet()
        fun available(d:Int,t:Int)=days[d]+"T"+times[t] !in occupied
        if(!available(dateIndex,timeIndex)){
         val first=times.indices.firstOrNull{available(dateIndex,it)}
         timeIndex=first?:0
        }
        label("Choose a date",18,true)
        val strip=HorizontalScrollView(this@Main).apply{isHorizontalScrollBarEnabled=false}
        val dayRow=LinearLayout(this@Main).apply{orientation=0}
        strip.addView(dayRow);addView(strip,LinearLayout.LayoutParams(-1,-2))
        val dateButtons=mutableListOf<Button>()
        val slotButtons=mutableListOf<Button>()
        fun buttonStyle(v:Button,selected:Boolean,enabled:Boolean=true){
         v.background=GradientDrawable().apply{setColor(if(selected)green else Color.WHITE);cornerRadius=dp(12).toFloat();setStroke(dp(1),if(selected)green else Color.rgb(209,221,223))}
         v.setTextColor(if(selected)Color.WHITE else if(enabled)ink else Color.GRAY);v.isEnabled=enabled
        }
        fun refreshSlots(){
         dateButtons.forEachIndexed{i,v->buttonStyle(v,i==dateIndex)}
         slotButtons.forEachIndexed{i,v->val free=available(dateIndex,i);v.text=times[i]+if(free)"" else " · Taken";buttonStyle(v,i==timeIndex&&free,free)}
        }
        days.forEachIndexed{i,date->
         val day=LocalDate.parse(date)
         val button=Button(this@Main).apply{
          text=day.format(java.time.format.DateTimeFormatter.ofPattern("EEE\ndd MMM",java.util.Locale.ENGLISH))
          isAllCaps=false;textSize=12f;minWidth=0;minimumWidth=0;setPadding(dp(3),dp(4),dp(3),dp(4))
          setOnClickListener{dateIndex=i;timeIndex=times.indices.firstOrNull{available(i,it)}?:0;refreshSlots()}
         }
         dateButtons.add(button);dayRow.addView(button,LinearLayout.LayoutParams(dp(74),dp(62)).apply{setMargins(dp(2),dp(4),dp(2),dp(4))})
        }
        strip.post{strip.scrollTo(dp(78)*dateIndex,0)}
        label("Choose a visit time",18,true)
        val slotRow=panel(true)
        times.forEachIndexed{i,_->
         val button=Button(this@Main).apply{isAllCaps=false;textSize=12f;minWidth=0;minimumWidth=0;setPadding(dp(3),0,dp(3),0);setOnClickListener{timeIndex=i;refreshSlots()}}
         slotButtons.add(button);slotRow.addView(button,LinearLayout.LayoutParams(0,dp(54),1f).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
        }
        refreshSlots()
        label(if(liveMode())"Requested time · partner must accept before the visit is confirmed." else "Demo availability · final reservation checked when you confirm.",14)
        with(explore){action(if(editFromReview)"Save visit time" else "Continue to payment"){
         if(!available(dateIndex,timeIndex))notice("Choose an available visit time")else checkoutNext()
        }}
       }
       2->{
        label("Select a payment method · ₹"+due,18,true)
        label(if(liveMode())"Real online payment requires administrator configuration. Simulated online payments are available in Cloud test bookings." else "Simulation only. No money is collected and no card information is needed.",14)
        if(liveMode())btn("Try online payments in test mode"){switchCheckoutToTest()}
        val pay=RadioGroup(this@Main).apply{orientation=RadioGroup.VERTICAL}
        if(!allowedPayment(payIndex)){payIndex=0;selectedUpiPackage=null}
        // IDs identify rows; several installed UPI apps share the same verified advance method.
        val choices=linkedMapOf<Int,Pair<Int,String?>>()
        fun heading(title:String){pay.label(title,17,true).apply{setPadding(0,dp(12),0,dp(7))}}
        fun option(key:String,name:String?=null,pkg:String?=null){
         val index=paymentKeys.indexOf(key)
         if(!allowedPayment(index))return
         val id=View.generateViewId();choices[id]=index to pkg
         pay.addView(RadioButton(this@Main).apply{
          this.id=id;text=name?:paymentMethods[index];textSize=15f;minHeight=dp(50);setTextColor(ink);setPadding(dp(12),0,dp(12),0)
          buttonTintList=android.content.res.ColorStateList.valueOf(green)
          background=surface(Color.WHITE,12,line)
          // Use the installed application's own icon only where Android exposes it.
          if(pkg!=null)runCatching{packageManager.getApplicationIcon(pkg)}.getOrNull()?.let{icon->
           icon.setBounds(0,0,dp(30),dp(30));compoundDrawablePadding=dp(10);setCompoundDrawables(null,null,icon,null)
          }
         },RadioGroup.LayoutParams(-1,-2).apply{bottomMargin=dp(6)})
        }
        if(liveMode()){
         if(advanceAvailable()){
          heading("Pay now with UPI")
          val apps=installedUpiApps()
          if(apps.isEmpty())pay.label("No compatible UPI apps detected. Install one or try the system UPI chooser.",13)
          apps.forEach{(pkg,name)->option("PHONEPE_ADVANCE",name+" · UPI",pkg)}
          option("PHONEPE_ADVANCE","Choose another UPI app")
         }else{heading("Online payments");pay.label("UPI advance is not enabled. The administrator can enable it in payment settings.",14)}
         heading("Pay after service")
         option("CASH");option("DIRECT_UPI")
         heading("Cards, wallets and other methods")
         pay.label("Not available for real payments. Switch to test mode to try a simulation.",14)
        }else{
         heading("UPI apps · simulation")
         listOf("UPI","GPAY","PHONEPE","PAYTM","CRED","SAMSUNG_PAY").forEach{option(it)}
         heading("Cards · simulation")
         listOf("CREDIT_CARD","DEBIT_CARD").forEach{option(it)}
         heading("Wallets · simulation")
         listOf("WALLET","AMAZON_PAY_WALLET","MOBIKWIK_WALLET").forEach{option(it)}
         heading("Net banking and pay later · simulation")
         listOf("NET_BANKING","PAY_LATER","LAZYPAY").forEach{option(it)}
         heading("Pay after service");option("CASH")
         heading("Test failure");option("DECLINE")
        }
        val initial=choices.entries.firstOrNull{it.value==Pair(payIndex,selectedUpiPackage)}
         ?:choices.entries.firstOrNull{it.value==Pair(payIndex,null)}?:choices.entries.first()
        payIndex=initial.value.first;selectedUpiPackage=initial.value.second
        fun refreshPayment(){for(i in 0 until pay.childCount){val row=pay.getChildAt(i);if(row is RadioButton){val selected=row.id==pay.checkedRadioButtonId;row.background=surface(if(selected)mint else Color.WHITE,12,if(selected)green else line)}}}
        pay.check(initial.key);refreshPayment()
        pay.setOnCheckedChangeListener{_,id->choices[id]?.let{payIndex=it.first;selectedUpiPackage=it.second;refreshPayment()}}
        addView(pay)
        root.panel(box=true).apply{with(explore){action(if(editFromReview)"Save payment" else "Review booking"){choices[pay.checkedRadioButtonId]?.let{payIndex=it.first;selectedUpiPackage=it.second;checkoutNext()}}}}
       }
       3->{
        label("Check the service, address and time before confirming.",14)
        if(bookingError.isNotBlank())label("Booking not confirmed: "+bookingError,16,true)
        panel(box=true).apply{
         label("Services",18,true)
         list.forEach{s->val n=cart[s.getInt("id")]?:0;if(n>0)label(s.getString("name")+" × "+n+"  ·  ₹"+n*s.getInt("price"))}
         label("Services ₹"+total+" · "+(if(liveMode())"Booking fee ₹" else "Demo booking fee ₹")+DEMO_FEE)
         if(noCall)label("Avoid calling before arrival",13)
         if(discount>0)label("RURAL10 −₹"+discount)
         label((if(liveMode())"Estimated total ₹" else "Total ₹")+due,20,true)
         btn("Edit cart"){tab="Cart";render()}
        }
        panel(box=true).apply{label("Service address",18,true);label("Booked by: "+bookingName);if(bookingMobile.isNotBlank())label("Contact: "+bookingMobile,14);label(address);label(if(bookingPin!=null)"Map pin attached" else "Written address only",13);btn("Preview in Google Maps"){openMap(address,bookingPin,false)};btn("Edit address"){checkoutEdit(0)}}
        panel(box=true).apply{label("Visit",18,true);label(dates()[dateIndex]+"  ·  "+times[timeIndex]);btn("Edit time"){checkoutEdit(1)}}
        panel(box=true).apply{
         label("Payment method",18,true)
         label(if(paymentKeys[payIndex]=="PHONEPE_ADVANCE")selectedUpiName()+" · pay now" else paymentMethods[payIndex])
         btn("Edit payment"){checkoutEdit(2)}
         label(if(!liveMode())"No payment will be collected in this test." else if(paymentKeys[payIndex]=="PHONEPE_ADVANCE")"Real advance via UPI. Booking request is saved first; bank verification is required before partner acceptance. No automatic refund." else if(paymentKeys[payIndex]=="DIRECT_UPI")"No advance payment. Pay by UPI after actual service; administrator verification required." else "Pay the agreed amount in cash after the service.",13)
        }
        if(url.isNotBlank())label("The test server calculates the final price at booking.",14)
        root.panel(box=true).apply{with(explore){action((if(liveMode()&&paymentKeys[payIndex]=="PHONEPE_ADVANCE")"Pay now with "+selectedUpiName()+" · ₹" else if(liveMode())"Request real booking · ₹" else "Confirm test booking · ₹")+due){
         if(liveMode()&&!liveReady())notice("Live bookings are paused")
         else if(!allowedPayment(payIndex)){checkoutEdit(2);notice("Choose an available payment method")}
         else if(liveMode()&&bookingMobile.isBlank()){checkoutEdit(0);notice("Enter a contact number")}
         else if(runCatching{addressDraft.validated()}.isFailure){checkoutEdit(0);notice("Enter a complete service address")}
         else if(runCatching{Demo.bookingContact(bookingName,bookingMobile)}.isFailure){checkoutEdit(0);notice("Check booking contact details")}
         else{bookingError="";request("jobs",JSONObject().put("id",if(firebaseMode()){if(pendingBookingId.isBlank())pendingBookingId=UUID.randomUUID().toString();pendingBookingId}else UUID.randomUUID().toString()).put("customerName",bookingName.trim()).put("customerMobile",bookingMobile).put("address",address.trim()).put("cart",JSONObject(cart.filterValues{it>0}.mapKeys{it.key.toString()})).put("slot",dates()[dateIndex]+"T"+times[timeIndex]).put("coupon",coupon).put("noCall",noCall).put("payment",Demo.paymentMode(paymentKeys[payIndex])).put("paymentMethod",paymentKeys[payIndex]).apply{bookingPin?.let{put("latitude",it.first);put("longitude",it.second)}})}
        }}}
       }
       else->label("Return to the cart to continue.",14)
      }
     }
    }
    "Confirmation"->{
     label(if(liveMode())"Booking request received" else "Test booking confirmed",26,true)
     label(if(liveMode())"Awaiting partner assignment" else "Awaiting partner",20,true)
     label("Booking reference: "+lastBookingId.take(8),14)
     val booked=(0 until jobs.length()).map{jobs.getJSONObject(it)}.firstOrNull{it.optString("id")==lastBookingId}
     if(booked!=null)panel(box=true).apply{
      label(booked.getString("items"),18,true)
      label("Booked by: "+booked.optString("customerName","Demo customer"));label(booked.getString("address"));label(paymentLabel(booked),14)
      label(booked.getString("slot").replace("T","  "))
      label("₹"+booked.getInt("total"),20,true)
      if(liveMode()&&isAdvance(booked))directUpiCard(booked)
     }
     label(if(liveMode()&&booked!=null&&isAdvance(booked))"Request saved. Submit your successful transaction reference for bank verification. A visit is not confirmed until a partner accepts." else if(liveMode())"Your request is saved even if no partner is available. The visit is not confirmed until a partner accepts. No advance payment is collected." else if(firebaseMode())"An approved Rural Partner on another phone can now accept this cloud test booking. No real visit or payment will take place." else "The partner test app can now accept your booking. No real visit or payment will take place.",14)
     with(explore){action("View bookings"){tab="Jobs";render();request()}}
     btn("Continue shopping"){tab="Home";render()}
    }
    else->label("Return to Home or Cart to continue.",14)
   }
  }
  if(partner)root.panel(true).apply{
   btn("My jobs",true){tab="Jobs";render();request()}
   btn("Check for updates",true){updater.check()}
  }else if(tab=="AcOptions")explore.acOptionFooter(root)
  else if(tab !in listOf("Checkout","Confirmation")){
   if(tab=="Cart"&&total>0)with(explore){root.box{pad(14,8);action(if(firebaseMode()||verified)"Continue to checkout · Address and slot" else "Continue with mobile"){beginCheckout()}}}
   explore.bottom(root,total)
  }
  setContentView(root)
  // On API 35 the window decor/controller may not exist before setContentView.
  // Only touch the controller of the attached view, including on subsequent renders.
  if(android.os.Build.VERSION.SDK_INT>=35)root.post{
   if(root.isAttachedToWindow){
    val light=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
    root.windowInsetsController?.setSystemBarsAppearance(if(home)0 else light,light)
    root.requestApplyInsets()
   }
  }
 }
}
