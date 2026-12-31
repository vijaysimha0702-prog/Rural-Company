package rc

import android.app.AlertDialog
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import android.text.*
import android.view.inputmethod.InputMethodManager
import org.json.JSONObject

class Explore(val a:Main){
 val navy=Color.rgb(6,41,59)
 val teal=Color.rgb(0,106,93)
 val gold=Color.rgb(255,210,134)
 val muted=Color.rgb(83,103,113)
 val white=Color.WHITE
 val soft=Color.rgb(242,246,247)
 val prefs=a.getSharedPreferences("explore",0)
 var group=-1
 var current=1
 var previous="Home"
 var cartPrevious="Home"
 var term=""
 val acFamilies=listOf(1,33,34,35,36)
 var acFamily=1
 var acSelected=1
 var acOptionsBack="Ac"
 var acPrevious="Home"
 private var acFooter:TextView?=null
 private fun service(id:Int)=services.firstOrNull{it.getInt("id")==id}
 private fun price(id:Int)=service(id)?.getInt("price")?:0
 private fun acOptions(family:Int)=services.filter{spec(it.getInt("id"))?.parent==family}
 private fun acTitle(family:Int)=when(family){1->"AC cleaning";33->"AC repair";34->"Gas refill & leak check";35->"AC installation";else->"AC removal"}
 private fun selectedInFamily(family:Int)=a.cart.entries.filter{spec(it.key)?.parent==family&&it.value>0}
 private fun openAc(family:Int=1,id:Int=family,fromCart:Boolean=false){
  acFamily=family
  acSelected=if(fromCart)id else selectedInFamily(family).firstOrNull()?.key?:id
  acOptionsBack=if(fromCart)"Cart" else "Ac"
  go("AcOptions")
 }
 fun editAc(id:Int){openAc(spec(id)?.parent?:id,id,true)}
 fun isAc(id:Int)=spec(id)?.parent in acFamilies

 val services get()=a.data.getJSONArray("services").let{arr->(0 until arr.length()).map{arr.getJSONObject(it)}}
 fun dp(n:Int)=a.dp(n)
 fun res(s:String)=a.resources.getIdentifier(s,"drawable",a.packageName)
 fun shape(color:Int,r:Int=16)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 fun View.pad(x:Int,y:Int=x)=setPadding(dp(x),dp(y),dp(x),dp(y))
 fun LinearLayout.place(v:View,w:Int=-1,h:Int=-2,weight:Float=0f){
  addView(v,LinearLayout.LayoutParams(if(w>0)dp(w) else w,if(h>0)dp(h) else h,weight))
 }
 fun LinearLayout.gap(size:Int)=place(Space(a),size,size)
 fun LinearLayout.box(row:Boolean=false,w:Int=-1,weight:Float=0f,init:LinearLayout.()->Unit={}):LinearLayout{
  val l=LinearLayout(a)
  l.orientation=if(row)0 else 1
  l.gravity=Gravity.CENTER_VERTICAL
  place(l,w,-2,weight);l.init();return l
 }
 fun LinearLayout.txt(s:String,sz:Int=14,col:Int=navy,bold:Boolean=false,weight:Float=0f):TextView{
  val t=TextView(a);t.text=s;t.textSize=sz.toFloat();t.setTextColor(col)
  t.includeFontPadding=false
  if(bold)t.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
  place(t,if(weight>0)0 else -2,-2,weight)
  return t
 }
 fun LinearLayout.pic(name:String,w:Int,h:Int,r:Int=0,tint:Int?=null):ImageView{
  val v=ImageView(a)
  v.setImageResource(res(name))
  v.scaleType=if(tint==null)ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
  if(tint!=null)v.setColorFilter(tint)
  if(r>0){v.background=shape(white,r);v.clipToOutline=true}
  place(v,w,h);return v
 }
 fun View.tap(f:()->Unit){isFocusable=true;setOnClickListener{if(!a.busy)f()}}
 fun go(target:String){if(target=="Cart"&&a.tab!="Cart")cartPrevious=a.tab;a.tab=target;a.render()}
 fun open(id:Int){
  if(isAc(id)){
   acPrevious=a.tab
   if(id==1)go("Ac")
   else openAc(spec(id)?.parent?:id,id)
  }else{previous=a.tab;current=id;go("Detail")}
 }
 fun back(){
  when(a.tab){
   "Detail"->go(previous)
   "Ac"->go(acPrevious)
   "AcOptions"->go(acOptionsBack)
   "Cart"->go(cartPrevious.takeIf{it !in listOf("Cart","Checkout","Confirmation")}?: "Home")
   "Home"->a.finish()
   else->go(if(a.partner)"Jobs" else "Home")
  }
 }
 fun location(){
  val input=EditText(a);input.hint="Village, town or city";input.setText(prefs.getString("area",""));input.isSingleLine=true
  val wrap=LinearLayout(a);wrap.orientation=1;wrap.pad(22,6)
  wrap.txt("India  ·  Demo service area",15,teal,true);wrap.place(input)
  wrap.txt("Use current location",15,teal,true).apply{pad(0,14);tap{a.locate(input)}}
  AlertDialog.Builder(a).setTitle("Service area").setMessage("Use a sample location for this demo.").setView(wrap)
   .setPositiveButton("Save"){_,_->val area=input.text.toString().trim().take(60);prefs.edit().putString("area",area).apply();a.address=area;a.render()}
   .setNegativeButton("Cancel",null).show()
 }
 fun LinearLayout.titleRow(title:String,link:String="",action:()->Unit={}){
  box(true){txt(title,20,navy,true,1f);if(link!="")txt(link,14,teal,true).apply{pad(2,8);tap(action)}}
 }
 fun LinearLayout.iconButton(icon:String,desc:String,action:()->Unit){
  pic("ic_"+icon,42,42,21,navy).apply{pad(10);contentDescription=desc;tap(action)}
 }
 fun LinearLayout.header(){
  box(true){
   pad(16,12);setBackgroundColor(navy)
   box(true,0,1f){
    pic("ic_pin",23,23,0,gold);gap(8)
    box(false,0,1f){
     txt("RURAL COMPANY",11,gold,true).letterSpacing=0.15f
     gap(3)
     val area=prefs.getString("area","").orEmpty().ifEmpty{"Set your location"}
     txt(area+"  ▾",18,white,true).apply{maxLines=1;ellipsize=TextUtils.TruncateAt.END}
    }
    tap{location()}
   }
   gap(8);iconButton("heart","Saved services"){term="";go("Saved")};gap(8)
   iconButton("person","Account"){go("Account")}
  }
  box{
   setBackgroundColor(navy);setPadding(dp(16),dp(4),dp(16),dp(12))
   box(true){
    background=shape(white,26);pad(15,14)
    pic("ic_search",20,20,0,muted);gap(10)
    txt("Search for a service",16,muted)
    tap{group=-1;term="";go("Search")}
   }
  }
 }
 fun LinearLayout.hero(){
  val frame=FrameLayout(a)
  val img=ImageView(a);img.setImageResource(res("estate"));img.scaleType=ImageView.ScaleType.CENTER_CROP
  frame.addView(img,FrameLayout.LayoutParams(-1,-1))
  val banner=LinearLayout(a);banner.orientation=1;banner.gravity=Gravity.CENTER_VERTICAL
  banner.background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(navy,0x9506293B.toInt(),0x0006293B))
  banner.pad(20,15)
  banner.txt("Home & farm",27,white,true).typeface=Typeface.create("serif",Typeface.BOLD)
  banner.txt("care at your door",22,white).typeface=Typeface.create("serif",Typeface.NORMAL)
  banner.gap(12)
  banner.txt("Explore services   →",13,navy,true).apply{background=shape(gold,20);pad(14,9)}
  frame.addView(banner,FrameLayout.LayoutParams(-1,-2))
  frame.tap{group=-1;term="";go("Services")}
  place(frame)
 }
 fun LinearLayout.rail(ids:List<Int>,dark:Boolean=false){
  val strip=HorizontalScrollView(a);strip.isHorizontalScrollBarEnabled=false
  val inner=LinearLayout(a);inner.pad(16,if(dark)14 else 6);strip.addView(inner)
  if(dark)strip.background=GradientDrawable().apply{
   setColor(navy);cornerRadii=floatArrayOf(0f,0f,0f,0f,dp(20).toFloat(),dp(20).toFloat(),dp(20).toFloat(),dp(20).toFloat())
  }
  val items=services.associateBy{it.getInt("id")}
  for(id in ids){
   val item=items[id]?:continue
   inner.box(false,if(dark)114 else 148){
    if(dark){
     background=shape(gold,14);clipToOutline=true;pad(1)
     pic(serviceImage(id),-1,79,12)
     txt(when(id){2->"Deep clean";1->"AC service";9->"Haircut";11->"Painting";else->item.getString("name")},13,navy,true).apply{gravity=Gravity.CENTER;layoutParams.width=-1;pad(2,6)}
    }else{
     pic(serviceImage(id),-1,119,15);gap(8)
     txt(item.getString("name"),15,navy,true);gap(4)
     txt("₹"+item.getInt("price")+"   ·   "+duration(id),13,muted)
    }
    tap{open(id)}
   };inner.gap(10)
  }
  place(strip)
 }
 fun duration(id:Int)=spec(id)?.minutes?.let{"$it min"}?:"Visit"
 fun home(page:LinearLayout)=with(page){
  header();hero();rail(listOf(2,1,9,11),true)
  box{
   pad(14,12)
   titleRow("Categories","See all"){group=-1;term="";go("Services")}
   for(i in 0..1){
    box(true){
     for(j in 0..3){
      val k=i*4+j
      box(false,0,1f){
       gravity=Gravity.CENTER;pad(3,7)
       pic("category"+k,-1,63).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
       gap(6);txt(categories[k].title,13,navy,true).gravity=Gravity.CENTER
       tap{group=k;term="";go("Services")}
      }
     }
    }
   }
  }
  box{pad(16,6);titleRow("Home essentials")}
  rail(listOf(15,16,17,3,4,8,10,12))
  box{pad(16,12);titleRow("Beauty & wellness")}
  rail(listOf(13,14,20,9))
  box{pad(16,12);titleRow("Smart home installation")}
  rail(listOf(18,19,12))
  box{pad(16,12);titleRow("For your farm")}
  rail(listOf(7,5,6));gap(20)
 }
 fun LinearLayout.top(s:String){
  box(true){iconButton("back","Back"){back()};gap(6);txt(s,21,navy,true,1f)}
  gap(14)
 }
 fun isSaved(id:Int)=prefs.getBoolean("save$id",false)
 fun LinearLayout.serviceRow(s:JSONObject){
  val id=s.getInt("id");val name=if(id==1)"AC service & repair" else s.getString("name")
  box(true){
   pad(0,12)
   pic(serviceImage(id),78,78,14);gap(12)
   box(false,0,1f){
    txt(name,16,navy,true);gap(5)
    txt(if(id==1)"Cleaning, repair, installation" else "₹"+s.getInt("price")+"   ·   "+duration(id),14,muted)
    gap(5);txt("View details",13,teal,true)
   }
   val n=a.cart[id]?:0
   val options=services.count{spec(it.getInt("id"))?.parent==id}
   txt(if(id==1) "Explore" else if(options>1) "$options options" else if(n==0)"+ Add" else "$n added",14,teal,true).apply{
    background=shape(Color.rgb(227,246,242),12);pad(12,12)
    tap{if(options>1||n>0)open(id)else{a.cart[id]=1;a.render()}}
   }
   tap{open(id)}
  }
  place(View(a).apply{setBackgroundColor(soft)},-1,1)
 }
 fun browse(page:LinearLayout)=with(page){
  pad(16,14)
  val category=categories.getOrNull(group)
  val saved=a.tab=="Saved"
  top(if(saved)"Saved services" else category?.title?:"All services")
  val search=EditText(a);search.background=shape(soft);search.setTextColor(navy);search.setHintTextColor(muted)
  search.hint="Try tap, wiring or tractor";search.isSingleLine=true;search.textSize=15f;search.pad(14,12)
  search.setText(term);search.setSelection(term.length)
  place(search);gap(8)
  val results=box{}
  fun filter(){
   results.removeAllViews()
   for(s in services){
    val id=s.getInt("id")
    if(saved&&!isSaved(id))continue
    if(!saved&&category!=null&&id !in category.services)continue
    if(!saved&&term.isBlank()&&(spec(id)?.parent!=id||(isAc(id)&&id!=1)))continue
    if(matchesService(id,s.getString("name"),term))results.serviceRow(s)
   }
   if(results.childCount==0){
    results.gap(20);results.txt(if(saved&&term.isEmpty())"Save services from their details page." else "No matching services here.",15,muted)
    results.txt("Browse all services  →",15,teal,true).apply{pad(0,14);tap{term="";group=-1;go("Services")}}
   }
  }
  filter()
  search.addTextChangedListener(object:TextWatcher{
   override fun beforeTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){}
   override fun afterTextChanged(s:Editable?){}
   override fun onTextChanged(s:CharSequence?,i:Int,n:Int,c:Int){term=s.toString();filter()}
  })
  if(a.tab=="Search")search.post{search.requestFocus();a.getSystemService(InputMethodManager::class.java).showSoftInput(search,0)}
 }
 fun acPage(page:LinearLayout)=with(page){
  pad(16,12);top("AC care")
  box(true){
   background=shape(soft,18);pad(12,12)
   box(false,0,1f){
    txt("Keep your home cool",23,navy,true);gap(6)
    txt("Cleaning, fault diagnosis, installation and removal.",14,muted)
    gap(8);txt("Sample rates · test bookings",12,teal,true)
   }
   gap(10);pic("service1",94,106,14)
  }
  gap(22);titleRow("Choose a service")
  gap(6)
  for(family in acFamilies){
   val options=acOptions(family)
   if(options.isEmpty())continue
   val selected=selectedInFamily(family)
   box{
    background=shape(soft,16);pad(14,12)
    box(true){
     box(false,0,1f){
      txt(acTitle(family),18,navy,true);gap(4)
      val min=options.minOf{it.getInt("price")}
      txt((if(options.size>1)"From " else "")+"₹"+min+"  ·  "+if(family==1)"1–9 AC units" else if(options.size>1)"${options.size} choices" else duration(family),14,teal,true)
     }
     gap(8)
     txt(if(selected.isEmpty())"Choose" else "Edit",14,teal,true).apply{background=shape(white,12);pad(14,12);tap{openAc(family)}}
    }
    gap(7)
    txt(when(family){1->"Foam and water-jet cleaning, filter care and basic gas check.";33->"Tell us what the AC is doing. Inspection and repair estimate.";34->"Leak inspection and compatible refrigerant refill.";35->"Select split or window AC installation.";else->"Select split or window AC removal."},14,muted)
    if(selected.isNotEmpty()){gap(6);txt(selected.joinToString{service(it.key)?.getString("name")?:acTitle(family)}+" in cart",13,teal,true)}
    tap{openAc(family)}
   }
   gap(10)
  }
  txt("Extra parts and work are quoted separately before service.",13,muted);gap(18)
 }
 fun acOptionPage(page:LinearLayout)=with(page){
  pad(16,12);top(acTitle(acFamily))
  val options=acOptions(acFamily)
  if(options.none{it.getInt("id")==acSelected})acSelected=options.firstOrNull()?.getInt("id")?:acFamily
  val isCleaning=acFamily==1
  txt(if(isCleaning)"How many ACs need cleaning?" else if(acFamily==33)"What needs attention?" else if(acFamily==34)"Review the gas refill service" else "Choose your AC type",22,navy,true)
  gap(6)
  txt(if(isCleaning)"Select one package for all your accessible split or window units." else "Select the service for your visit.",14,muted);gap(12)
  val choices=mutableListOf<Pair<Int,LinearLayout>>()
  lateinit var summary:TextView
  lateinit var included:TextView
  lateinit var excluded:TextView
  lateinit var saveLabel:TextView
  fun refresh(){
   for((id,card) in choices){
    val chosen=id==acSelected
    card.background=shape(if(chosen)Color.rgb(224,244,238) else soft,12).apply{setStroke(dp(if(chosen)2 else 1),if(chosen)teal else Color.rgb(217,226,228))}
    card.isSelected=chosen
   }
   val item=spec(acSelected)
   summary.text="₹"+price(acSelected)+"   ·   "+duration(acSelected)
   included.text=item?.scope.orEmpty()
   excluded.text=item?.excludes.orEmpty()
   val units=if(isCleaning)options.indexOfFirst{it.getInt("id")==acSelected}+1 else 1
   val saving=if(isCleaning)units*price(1)-price(acSelected) else 0
   saveLabel.text=if(saving>0)"You save ₹$saving compared with individual cleaning" else "Test price · final total shown in cart"
   acFooter?.text=if(selectedInFamily(acFamily).isNotEmpty())"Update cart  ·  ₹"+price(acSelected) else "Add to cart  ·  ₹"+price(acSelected)
  }
  fun LinearLayout.choice(item:JSONObject,w:Int=-1,weight:Float=0f){
   val id=item.getInt("id")
   box(false,w,weight){
    pad(10,10)
    val idx=options.indexOf(item)+1
    txt(if(isCleaning)"$idx "+if(idx==1)"AC" else "ACs" else item.getString("name"),15,navy,true)
    gap(5);txt("₹"+item.getInt("price"),15,teal,true)
    choices.add(id to this)
    contentDescription=(if(isCleaning)"$idx "+if(idx==1)"AC" else "ACs" else item.getString("name"))+", ₹"+item.getInt("price")
    tap{acSelected=id;refresh()}
   }
  }
  if(isCleaning){
   for(row in options.chunked(3)){
    box(true){row.forEachIndexed{i,item->if(i>0)gap(7);choice(item,0,1f)}}
    gap(7)
   }
  }else for(item in options){choice(item);gap(7)}
  gap(12)
  box{
   background=shape(soft,16);pad(14,12)
   summary=txt("",20,navy,true)
   gap(4);saveLabel=txt("",13,teal,true)
   gap(14);txt("What’s included",16,navy,true);gap(5);included=txt("",14,muted)
   gap(12);txt("Not included",16,navy,true);gap(5);excluded=txt("",14,muted)
   gap(8);txt("Additional work needs your approval.",13,muted)
  }
  gap(20);refresh()
 }
 fun acOptionFooter(root:LinearLayout){
  acFooter=null
  with(root){
   box{
    background=shape(white,0);pad(16,10)
    acFooter=txt(if(selectedInFamily(acFamily).isNotEmpty())"Update cart  ·  ₹"+price(acSelected) else "Add to cart  ·  ₹"+price(acSelected),16,white,true).apply{
     background=shape(teal,14);layoutParams.width=-1;gravity=Gravity.CENTER;pad(8,16)
     tap{
      if(service(acSelected)==null)return@tap
      // A package represents the entire selection; don't silently accumulate duplicate packages.
      replaceAcPackage(a.cart,acSelected)
      go(acOptionsBack)
     }
    }
   }
  }
 }
 fun detail(page:LinearLayout)=with(page){
  val id=current;val s=services.first{it.getInt("id")==id}
  pad(16,12);top("Service details")
  pic(serviceImage(id),-1,224,20);gap(18)
  titleRow(s.getString("name"),if(isSaved(id))"Saved ✓" else "♡  Save"){
   prefs.edit().putBoolean("save$id",!isSaved(id)).apply();a.render()
  }
  txt("₹"+s.getInt("price")+"   ·   About "+duration(id),17,teal,true)
  gap(18);txt("What’s included",17,navy,true);gap(6)
  txt(spec(id)?.scope.orEmpty(),15,muted).setLineSpacing(dp(3).toFloat(),1f)
  gap(8);txt("Not included",15,navy,true);txt(spec(id)?.excludes.orEmpty(),14,muted)
  gap(6);txt(if(spec(id)?.source=="Rural demo")"Rural Company test rate" else "Reference-based test rate · not a live quote",12,muted)
  gap(20)
  val n=a.cart[id]?:0
  box(true){
   txt("Quantity",16,navy,true,1f)
   if(n>0)iconText("−"){a.cart[id]=n-1;a.render()}
   txt("  $n  ",17,navy,true)
   if(n<9)iconText("+"){a.cart[id]=n+1;a.render()}
  }
  gap(16)
  if(n==0)action("Add to cart   ·   ₹"+s.getInt("price")){a.cart[id]=1;a.render()}
  else txt("In cart   ·   ₹"+n*s.getInt("price"),16,teal,true)
  val family=spec(id)?.parent?:id
  val alternatives=services.filter{spec(it.getInt("id"))?.parent==family&&it.getInt("id")!=id}
  if(alternatives.isNotEmpty()){
   gap(18);txt("Choose another option",18,navy,true)
   for(option in alternatives){
    val oid=option.getInt("id")
    val count=a.cart[oid]?:0
    box(true){
     pad(0,9)
     box(false,0,1f){
      txt(option.getString("name"),15,navy,true)
      txt("₹"+option.getInt("price")+"  ·  "+duration(oid),13,muted)
      if(family==1){
       val units=spec(oid)?.name?.substringAfter("· ")?.substringBefore(" ")?.toIntOrNull()?:1
       val saving=units*(services.firstOrNull{it.getInt("id")==1}?.getInt("price")?:625)-option.getInt("price")
       if(saving>0)txt("Save ₹"+saving+" vs individual cleaning",12,teal,true)
      }
      tap{current=oid;a.render()}
     }
     if(count==0)txt("+ Add",14,teal,true).apply{background=shape(soft);pad(12);tap{a.cart[oid]=1;a.render()}}
     else{iconText("−"){a.cart[oid]=count-1;a.render()};txt(" $count ",14,navy,true);if(count<9)iconText("+"){a.cart[oid]=count+1;a.render()}}
    }
   }
  }
  gap(20);txt("When can I schedule?",15,navy,true);gap(5)
  txt("Pick a time in the next 14 days at checkout. This is a test booking.",14,muted)
  gap(16);txt("Before your visit",15,navy,true);gap(5)
  txt("Confirm the professional’s identity and agree on any extra charges before work starts. Never share a banking PIN.",14,muted)
  gap(18);txt("Can I cancel?",15,navy,true);gap(5)
  txt("Open Bookings to cancel before the partner accepts.",14,muted);gap(20)
 }
 fun LinearLayout.iconText(s:String,f:()->Unit){
  txt(s,20,teal,true).apply{background=shape(soft);gravity=Gravity.CENTER;layoutParams.width=dp(48);layoutParams.height=dp(48);tap(f)}
 }
 fun LinearLayout.action(s:String,f:()->Unit){
  txt(s,16,white,true).apply{background=shape(teal,14);layoutParams.width=-1;gravity=Gravity.CENTER;pad(8,15);tap(f)}
 }
 fun account(page:LinearLayout)=with(page){
  pad(16,12);top("My account")
  txt(if(a.url.isEmpty())"On-device demo" else "Test server",22,teal,true);gap(6)
  txt("Use sample details only. No real payments or home visits.",15,muted);gap(20)
  for((label,route) in listOf("Service area" to "Area","My bookings" to "Jobs","Saved services" to "Saved","Connection settings" to "Connect")){
   box(true){
    pad(0,16);txt(label,16,navy,true,1f);pic("ic_arrow",19,19,0,teal)
    tap{term="";if(route=="Area")location() else go(route)}
   }
  }
  if(a.verified)action("End test session"){a.verified=false;a.coupon="";a.cart.clear();a.address="";go("Home")}
  gap(24);txt("Rural Company   ·   1.4.0 test",13,muted)
 }
 fun bottom(root:LinearLayout,total:Int)=with(root){
  val count=a.cart.values.sum()
  if(count>0&&a.tab !in listOf("Cart","Jobs","Connect","Account")){
   box{pad(14,6);action("$count "+(if(count==1)"item" else "items")+"   ·   ₹$total       View cart   →"){go("Cart")}}
  }
  box(true){
   setBackgroundColor(white);elevation=dp(6).toFloat();pad(4,4)
   val tabs=listOf("Home","Services","Jobs","Cart","Account")
   tabs.forEachIndexed{i,t->
    val active=a.tab==t||(t=="Services"&&a.tab in listOf("Search","Detail","Ac","AcOptions"))
    val color=if(active)teal else muted
    box(false,0,1f){
     gravity=Gravity.CENTER;pad(0,7)
     if(active)background=shape(Color.rgb(231,247,242),16)
     pic("ic_"+listOf("home","grid","calendar","bag","person")[i],22,22,0,color)
     gap(5);txt(listOf("Home","Services","Bookings","Cart","Account")[i],11,color,active)
     tap{group=-1;term="";go(t);if(t=="Jobs")a.request()}
    }
   }
  }
 }
}

