package rc

import android.app.AlertDialog
import android.app.Dialog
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
 val soft=Color.rgb(246,249,248)
 val border=Color.rgb(221,231,229)
 val mint=Color.rgb(232,246,240)
 val prefs=a.getSharedPreferences("explore",0)
 var group=-1
 var current=1
 var electricalSection=0
 var electricalPrevious="Home"
 var repairFamily=4
 var repairSection=0
 var repairPrevious="Home"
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
 fun card(color:Int=white,r:Int=16)=shape(color,r).apply{setStroke(dp(1),border)}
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
  t.typeface=Typeface.create(if(bold)"sans-serif-medium" else "sans-serif",Typeface.NORMAL)
  t.setLineSpacing(dp(2).toFloat(),1f)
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
 fun go(target:String){if(target=="Cart"&&a.tab!="Cart")cartPrevious=a.tab;a.tab=target;a.render();if(target=="Account")a.accountAuth.restore()}
 fun open(id:Int){
  if(spec(id)?.parent==3){
   if(a.tab!="Electrical")electricalPrevious=a.tab
   electricalSection=electricalTasks.indexOfFirst{(_,tasks)->tasks.any{ id in it.second }}.coerceAtLeast(0)
   if(id==3)electricalSection=0
   go("Electrical")
   if(id!=3)electricalTasks.flatMap{it.second}.firstOrNull{id in it.second}?.let{electricalSheet(it.first,it.second)}
  }else if(spec(id)?.parent in listOf(4,8)){
   if(a.tab!="RepairTrade")repairPrevious=a.tab
   repairFamily=spec(id)!!.parent
   val tasks=repairTasks(repairFamily)
   repairSection=tasks.indexOfFirst{(_,groups)->groups.any{id in it.second}}.coerceAtLeast(0)
   if(id==repairFamily)repairSection=0
   go("RepairTrade")
   if(id!=repairFamily)tasks.flatMap{it.second}.firstOrNull{id in it.second}?.let{electricalSheet(it.first,it.second)}
  }else if(isAc(id)){
   acPrevious=a.tab
   if(id==1)go("Ac")
   else openAc(spec(id)?.parent?:id,id)
  }else{previous=a.tab;current=id;go("Detail")}
 }
 fun back(){
  when(a.tab){
   "Detail"->go(previous)
   "Electrical"->go(electricalPrevious)
   "RepairTrade"->go(repairPrevious)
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
  wrap.txt(if(a.liveMode())"India · Service area" else "India · Demo service area",15,teal,true);wrap.place(input)
  wrap.txt("Use current location",15,teal,true).apply{pad(0,14);tap{a.locate(input)}}
  AlertDialog.Builder(a).setTitle("Service area").setMessage("Use a sample location for this demo.").setView(wrap)
   .setPositiveButton("Save"){_,_->val area=input.text.toString().trim().take(60);prefs.edit().putString("area",area).apply();a.render()}
   .setNegativeButton("Cancel",null).show()
 }
 fun LinearLayout.titleRow(title:String,link:String="",action:()->Unit={}){
  box(true){txt(title,20,navy,true,1f);if(link!="")txt(link,14,teal,true).apply{pad(2,8);tap(action)}}
 }
 fun LinearLayout.iconButton(icon:String,desc:String,action:()->Unit){
  pic("ic_"+icon,42,42,21,navy).apply{pad(10);contentDescription=desc;tap(action);if(desc=="Account")setOnClickListener{action()}}
 }
 fun LinearLayout.header(){
  box(true){
   pad(16,12);setBackgroundColor(navy)
   box(true,0,1f){
    pic("ic_pin",23,23,0,gold);gap(8)
    box(false,0,1f){
     txt("RURAL COMPANY",11,gold,true).letterSpacing=0.15f
     gap(3)
     val area=a.savedAddressLabel().ifBlank{"Add service address"}
     txt(area+"  ▾",18,white,true).apply{maxLines=1;ellipsize=TextUtils.TruncateAt.END}
    }
    contentDescription=if(a.savedAddressLabel().isBlank())"Add service address" else "Manage service address";tap{a.manageAddresses()}
   }
   gap(8);iconButton("heart","Saved services"){term="";go("Saved")};gap(8)
   iconButton("person","Account"){go("Account")}
  }
  box{
   setBackgroundColor(navy);setPadding(dp(16),dp(4),dp(16),dp(12))
   box(true){
    background=shape(white,14);pad(15,14)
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
  banner.txt("Home & farm",28,white,true)
  banner.txt("care at your door",21,white)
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
       pic("category"+k,-1,63,12).apply{scaleType=ImageView.ScaleType.FIT_CENTER;background=card(soft,12)}
       gap(6);txt(categories[k].title,13,navy,true).gravity=Gravity.CENTER
       tap{group=k;term="";if(k==2)repairMenu() else go("Services")}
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
  box(true){iconButton("back","Back"){back()};gap(8);txt(s,23,navy,true,1f)}
  gap(9);place(View(a).apply{setBackgroundColor(border)},-1,1);gap(12)
 }
 fun isSaved(id:Int)=prefs.getBoolean("save$id",false)
 fun LinearLayout.serviceRow(s:JSONObject){
  val id=s.getInt("id");val name=when(id){1->"AC service & repair";3->"Electrician";4->"Plumber";8->"Carpenter";else->s.getString("name")}
  box(true){
   background=card(white,15);pad(10,12)
   pic(serviceImage(id),70,70,12);gap(10)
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
  gap(8)
 }
 fun browse(page:LinearLayout)=with(page){
  pad(16,14)
  val category=categories.getOrNull(group)
  val saved=a.tab=="Saved"
  top(if(saved)"Saved services" else category?.title?:"All services")
  val search=EditText(a);search.background=card(soft,12);search.setTextColor(navy);search.setHintTextColor(muted)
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
   background=card(mint,18);pad(12,12)
   box(false,0,1f){
    txt("Keep your home cool",23,navy,true);gap(6)
    txt("Cleaning, fault diagnosis, installation and removal.",14,muted)
    gap(8);txt(if(a.liveMode())"Estimated rates · confirm with your partner" else "Sample rates · test bookings",12,teal,true)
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
    background=card(white,16);pad(14,12)
    box(true){
     box(false,0,1f){
      txt(acTitle(family),18,navy,true);gap(4)
      val min=options.minOf{it.getInt("price")}
      txt((if(options.size>1)"From " else "")+"₹"+min+"  ·  "+if(family==1)"1–9 AC units" else if(options.size>1)"${options.size} choices" else duration(family),14,teal,true)
     }
     gap(8)
     txt(if(selected.isEmpty())"Choose" else "Edit",14,teal,true).apply{background=shape(mint,10);pad(14,12);tap{openAc(family)}}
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
   saveLabel.text=if(saving>0)"You save ₹$saving compared with individual cleaning" else if(a.liveMode())"Estimated price · total shown in cart" else "Test price · final total shown in cart"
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
   background=card(mint,16);pad(14,12)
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
  txt("₹"+s.getInt("price")+"   ·   About "+duration(id),19,teal,true).apply{background=shape(mint,10);pad(12,9)}
  gap(18);txt("What’s included",17,navy,true);gap(6)
  txt(spec(id)?.scope.orEmpty(),15,muted).setLineSpacing(dp(3).toFloat(),1f)
  gap(8);txt("Not included",15,navy,true);txt(spec(id)?.excludes.orEmpty(),14,muted)
  gap(6);txt(if(a.liveMode())"Estimated rate · confirm before service" else if(spec(id)?.source=="Rural demo")"Rural Company test rate" else "Reference-based test rate · not a live quote",12,muted)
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
  txt(if(a.liveMode())"Request a time in the next 14 days. Your partner must accept." else "Pick a time in the next 14 days at checkout. This is a test booking.",14,muted)
  gap(16);txt("Before your visit",15,navy,true);gap(5)
  txt("Confirm the professional’s identity and agree on any extra charges before work starts. Never share a banking PIN.",14,muted)
  gap(18);txt("Can I cancel?",15,navy,true);gap(5)
  txt("Open Bookings to cancel before the partner accepts.",14,muted);gap(20)
 }
 fun LinearLayout.iconText(s:String,f:()->Unit){
  txt(s,20,teal,true).apply{background=shape(soft);gravity=Gravity.CENTER;layoutParams.width=dp(48);layoutParams.height=dp(48);tap(f)}
 }
 fun LinearLayout.action(s:String,f:()->Unit){
  txt(s,16,white,true).apply{background=android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF),shape(teal,12),null);layoutParams.width=-1;minHeight=dp(50);gravity=Gravity.CENTER;pad(10,14);tap(f)}
 }
 val electricalTasks=listOf(
  "Switches & sockets" to listOf("Plug replacement" to listOf(200,201),"Switch and socket fitting" to listOf(202,224,203,225),"Switchboard repair" to listOf(204,205,206,114),"Surface switchbox" to listOf(207),"Fan regulator" to listOf(208)),
  "Fans" to listOf("Fan installation" to listOf(112,209,210,117),"Fan repair" to listOf(211)),
  "Lighting" to listOf("Light fitting" to listOf(212,213,214,215,113)),
  "Wiring" to listOf("Wiring assessment" to listOf(118,216)),
  "Safety & backup" to listOf("Breaker and inverter" to listOf(116,217,218)),
  "Doorbells & security" to listOf("Doorbell service" to listOf(115,219),"Camera assessment" to listOf(220)),
  "TV & audio" to listOf("Mounting service" to listOf(221,222)),
  "EV charging" to listOf("Charging point assessment" to listOf(223)),
  "Consultation" to listOf("Electrical fault assessment" to listOf(3))
 )
 fun repairMenu(){
  val dialog=Dialog(a)
  val body=LinearLayout(a).apply{orientation=1;pad(20,20);background=shape(white,24)}
  with(body){
   titleRow("Home repairs","Close"){dialog.dismiss()}
   gap(12)
   for((id,title) in listOf(3 to "Electrician",4 to "Plumber",8 to "Carpenter")){
    box(true){pad(0,9);pic(serviceImage(id),56,56,12);gap(12);txt(title,18,navy,true,1f);txt("›",24,teal);tap{dialog.dismiss();open(id)}}
   }
   gap(12);titleRow("Home installations")
   for((id,title) in listOf(112 to "Fan installation",207 to "Switchbox installation",221 to "TV mounting")){
    txt(title,16,teal,true).apply{pad(0,14);tap{dialog.dismiss();open(id)}}
   }
   action("Browse all repairs"){dialog.dismiss();go("Services")}
  }
  dialog.setContentView(body);dialog.show()
  dialog.window?.apply{setBackgroundDrawableResource(android.R.color.transparent);setLayout(-1,-2);setGravity(Gravity.BOTTOM)}
 }
 fun repairTasks(family:Int)=if(family==4)listOf(
  "Taps & mixers" to listOf("Tap repair" to listOf(226,227),"Tap fitting" to listOf(228,119),"Tap accessories" to listOf(229)),
  "Toilets" to listOf("Hand spray and seat" to listOf(230,231),"Flush tank service" to listOf(232,233,121),"New toilet assessment" to listOf(125)),
  "Showers" to listOf("Shower fitting" to listOf(122,234,235),"Shower repair" to listOf(236)),
  "Bathroom fittings" to listOf("Wall fittings" to listOf(237,238)),
  "Basins & sinks" to listOf("Basin drainage" to listOf(239,120),"Basin installation" to listOf(240)),
  "Drains & leaks" to listOf("Drain cover" to listOf(241),"Leak assessment" to listOf(124)),
  "Appliance connections" to listOf("Inlet connection" to listOf(242)),
  "Tanks & motors" to listOf("Tank service" to listOf(123,243)),
  "Consultation" to listOf("Plumbing inspection" to listOf(4))
 ) else listOf(
  "Doors" to listOf("Door service" to listOf(244,245),"Door hinges" to listOf(126)),
  "Cupboards & drawers" to listOf("Cupboard service" to listOf(248,130),"Drawer service" to listOf(249,250)),
  "Wall décor & mirrors" to listOf("Mounting" to listOf(251,252,253,131)),
  "Locks & latches" to listOf("Lock and latch service" to listOf(246,247,127)),
  "Curtains & windows" to listOf("Curtain rod mounting" to listOf(128)),
  "Furniture repair" to listOf("Furniture fittings" to listOf(254,255,256)),
  "Furniture assembly" to listOf("Flat-pack assembly" to listOf(129)),
  "Consultation" to listOf("Carpentry inspection" to listOf(8))
 )
 fun repairPage(page:LinearLayout)=with(page){
  pad(16,12);top(if(repairFamily==4)"Plumber" else "Carpenter")
  box{background=shape(navy,20);pad(16,18);txt(if(repairFamily==4)"Plumbing for every room" else "Repairs and fitting for your home",23,white,true);gap(8);txt("Pick the exact task and review the labour price.",14,gold);gap(6);txt("Test rates · parts and additional work quoted separately",13,white)}
  gap(18);titleRow("Find your job")
  val tasks=repairTasks(repairFamily)
  tasks.chunked(3).forEachIndexed{r,items->box(true){
   items.forEachIndexed{c,entry->
    val i=r*3+c
    box(false,0,1f){pad(4,5);txt(entry.first,14,if(i==repairSection)white else navy,true).apply{background=shape(if(i==repairSection)teal else soft,12);gravity=Gravity.CENTER;layoutParams.width=-1;minHeight=dp(62);pad(4,5);tap{repairSection=i;a.render()}}}
   }
  }}
  gap(18);titleRow(tasks[repairSection].first)
  for((name,ids) in tasks[repairSection].second){
   val available=ids.filter{service(it)!=null};if(available.isEmpty())continue
   val count=available.sumOf{a.cart[it]?:0}
   box{pad(12,14);background=card(white,16)
    box(true){pic(serviceImage(available.first()),54,54,10);gap(9)
     box(false,0,1f){txt(name,18,navy,true).apply{tap{electricalSheet(name,available)}};gap(6);txt((if(available.size>1)"From " else "")+"₹"+available.minOf{price(it)}+" · "+available.size+" option"+(if(available.size==1)"" else "s"),14,muted)}
     txt(if(count>0)"$count selected" else "Choose",15,teal,true).apply{background=shape(mint,10);pad(10,12);tap{electricalSheet(name,available)}}
    }
    gap(10);txt("See service details",14,teal,true).apply{tap{electricalSheet(name,available)}}
   };gap(10)
  }
  gap(20)
 }
 fun electricalPage(page:LinearLayout)=with(page){
  pad(16,12);top("Electrician")
  box{background=shape(navy,20);pad(16,18);txt("Electrical care for your home",23,white,true);gap(8);txt("Choose the job and exact option before booking.",14,gold);gap(6);txt(if(a.liveMode())"Estimated rates · materials quoted separately" else "Demo rates · materials quoted separately",13,white)}
  gap(18);titleRow("Find your job")
  electricalTasks.chunked(3).forEachIndexed{r,items->
   box(true){
    items.forEachIndexed{c,entry->
     val i=r*3+c
     box(false,0,1f){pad(4,5)
      txt(entry.first,14,if(i==electricalSection)white else navy,true).apply{background=shape(if(i==electricalSection)teal else soft,12);gravity=Gravity.CENTER;layoutParams.width=-1;minHeight=dp(62);pad(4,5);tap{electricalSection=i;a.render()}}
     }
    }
   }
  }
  gap(18);titleRow(electricalTasks[electricalSection].first)
  for((name,ids) in electricalTasks[electricalSection].second){
   val available=ids.filter{service(it)!=null};if(available.isEmpty())continue
   val count=available.sumOf{a.cart[it]?:0}
   box{pad(12,14);background=card(white,16)
    box(true){
     pic(serviceImage(available.first()),54,54,10);gap(9)
     box(false,0,1f){txt(name,18,navy,true).apply{tap{electricalSheet(name,available)}};gap(8);txt("From ₹"+available.minOf{price(it)}+" · "+available.size+" options",14,muted)}
     txt(if(count>0)"$count selected" else "Choose",15,teal,true).apply{background=shape(mint,10);pad(10,12);tap{electricalSheet(name,available)}}
    }
    gap(10);txt("See service details",14,teal,true).apply{tap{electricalSheet(name,available)}}
   };gap(10)
  }
  gap(12);titleRow("Often booked together")
  listOf(211,208,212).filter{service(it)!=null}.forEach{id->txt(spec(id)!!.name+" · ₹"+price(id),15,teal,true).apply{pad(0,10);tap{electricalSheet(spec(id)!!.name,listOf(id))}}}
  gap(20)
 }
 fun electricalSheet(title:String,ids:List<Int>){
  val dialog=Dialog(a)
  val root=LinearLayout(a).apply{orientation=1;pad(16,12);background=shape(white,22)}
  with(root){titleRow(title,"Close"){dialog.dismiss()};gap(10)}
  val scroll=ScrollView(a);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  val body=LinearLayout(a).apply{orientation=1};scroll.addView(body)
  val footer=TextView(a).apply{textSize=16f;setTextColor(white);gravity=Gravity.CENTER;background=shape(teal,14);pad(12,14)}
  fun refresh(){
   body.removeAllViews()
   with(body){
    ids.filter{service(it)!=null}.forEach{id->
     val info=spec(id)!!
     box{background=card(white,14);pad(12,12)
      box(true){pic(serviceImage(id),60,60,10);gap(10);box(false,0,1f){txt(info.name,17,navy,true);gap(7);txt("₹"+price(id)+" · "+duration(id),15,teal,true)}};gap(6);txt(info.scope,14,muted);gap(5);txt("Not included: "+info.excludes,13,muted)
      gap(8);box(true){
       val n=a.cart[id]?:0
       if(n>0){iconText("−"){if(n==1)a.cart.remove(id) else a.cart[id]=n-1;refresh()};gap(12);txt("$n",17,navy,true);gap(12)}
       txt(if(n==0)"Add "+info.name.lowercase() else "+",15,teal,true).apply{background=shape(mint,10);pad(10,12);tap{if(n<9){a.cart[id]=n+1;refresh()}}}
      }
     };gap(10)
    }
    titleRow("What the visit covers");gap(8);txt("Selected labour and a basic check. Materials and additional work are not included.",14,muted)
    gap(16);titleRow("How the visit works");gap(8)
    txt("1. Assess the job on site\n2. Agree on additional charges, if needed\n3. Complete the selected work",15,navy)
    gap(18);titleRow("Customer feedback");gap(8);txt("No verified Rural Company reviews yet.",14,muted);gap(20)
   }
   val n=ids.sumOf{a.cart[it]?:0};val sum=ids.sumOf{(a.cart[it]?:0)*price(it)}
   footer.text="Done · $n selected · ₹$sum"
  }
  root.place(footer);footer.tap{dialog.dismiss()};refresh()
  dialog.setContentView(root);dialog.setOnDismissListener{a.render()};dialog.show()
  dialog.window?.apply{setBackgroundDrawableResource(android.R.color.transparent);setLayout(-1,(a.resources.displayMetrics.heightPixels*0.83).toInt());setGravity(Gravity.BOTTOM)}
 }
 private fun helpCenter(){
  AlertDialog.Builder(a).setTitle("Rural Company help centre")
   .setItems(arrayOf("Bookings and cancellations","Address and partner navigation","Payments and refunds","Login and verification","App updates")){_,which->
    val details=listOf(
     "Open My bookings to see the current status, reschedule or cancel an eligible booking. Visits are simulated in this version.",
     "Save a service address or enter it at checkout. A map pin can be added at checkout or in Manage addresses. The partner receives the address after accepting a booking.",
     "All online payment choices are simulations. No money is charged and no card or UPI credentials are stored.",
     "Sign in with your email and password. Use Manage profile to send or check an email verification link. Mobile SMS verification is not enabled on the free plan.",
     "Use Check for updates to download a signed update when it is available."
    )
    AlertDialog.Builder(a).setTitle("Help & support").setMessage(details[which]).setPositiveButton("Done",null).show()
   }.setNegativeButton("Close",null).show()
 }
 private fun myRatings(){
  val jobs=a.data.getJSONArray("jobs")
  val rated=(0 until jobs.length()).map{jobs.getJSONObject(it)}.filter{it.optInt("rating") in 1..5}
  val message=if(rated.isEmpty())"No ratings yet. You can rate completed demo bookings from My bookings."
   else rated.joinToString("\n\n"){it.optString("items")+"  ·  "+it.optInt("rating")+"/5"}
  AlertDialog.Builder(a).setTitle("My ratings").setMessage(message).setPositiveButton("Close",null).show()
 }
 private fun LinearLayout.accountRow(icon:String,title:String,detail:String="",action:()->Unit){
  box(true){
   pad(10,13);pic("ic_"+icon,22,22,0,teal);gap(13)
   box(false,0,1f){
    txt(title,16,navy,true)
    if(detail.isNotBlank()){gap(4);txt(detail,12,muted).apply{maxLines=2;ellipsize=TextUtils.TruncateAt.END}}
   }
   gap(8);pic("ic_arrow",18,18,0,muted)
   tap(action);contentDescription=title
  }
  place(View(a).apply{setBackgroundColor(Color.rgb(234,239,238))},-1,1)
 }
 private fun LinearLayout.accountQuick(icon:String,title:String,detail:String,task:()->Unit){
  box(false,0,1f){
   background=card(white,16);pad(13,14)
   pic("ic_"+icon,28,28,0,teal);gap(10)
   txt(title,16,navy,true);gap(4);txt(detail,12,muted)
   tap(task);contentDescription=title
  }
 }
 fun account(page:LinearLayout)=with(page){
  pad(16,14);top("My account")
  val saved=a.accountAuth.summary()
  box{
   background=shape(navy,20);pad(17,17)
   box(true){
    val initial=saved?.name?.trim()?.firstOrNull()?.uppercaseChar()?.toString()?:"RC"
    txt(initial,22,Color.rgb(16,67,54),true).apply{layoutParams=LinearLayout.LayoutParams(dp(50),dp(50));gravity=Gravity.CENTER;background=shape(Color.rgb(240,234,214),25)}
    gap(12)
    box(false,0,1f){
     txt(saved?.name?.ifBlank{"Signed in"}?:if(a.accountAuth.restoringAccount())"Loading account…" else "Welcome",24,white,true)
     if(saved!=null){
      if(saved.mobile.isNotBlank()){gap(6);txt(saved.mobile,15,white)}
      gap(4);txt(saved.email,14,white)
     }else{gap(6);txt("Sign in to manage your profile",13,Color.rgb(209,235,220))}
    }
   }
   if(saved!=null){
    gap(12)
    txt(if(saved.emailVerified)"Email verified" else "Email not verified",12,Color.rgb(224,236,206),true)
    if(saved.mobile.isNotBlank()){gap(4);txt("Mobile not SMS-verified",12,Color.rgb(224,236,206))}
    if(saved.town.isNotBlank()){gap(5);txt(saved.town,14,white)}
    gap(12)
    txt("Edit profile",14,Color.rgb(16,67,54),true).apply{background=shape(Color.rgb(240,234,214),12);pad(13,10);tap{a.accountAuth.open()}}
   }else if(!a.accountAuth.restoringAccount()){
    gap(12);txt("Sign in / Register / Profile",14,Color.rgb(16,67,54),true).apply{background=shape(Color.rgb(240,234,214),12);pad(13,12);tap{a.accountAuth.open()}}
   }
  }
  if(a.accountAuth.refreshError().isNotBlank()){
   gap(8);txt(a.accountAuth.refreshError(),14,muted)
   action("Retry account refresh"){a.accountAuth.restore(force=true)}
  }
  gap(16)
  box(true){
   accountQuick("calendar","My bookings","Track and manage"){go("Jobs");a.request()}
   gap(10)
   accountQuick("help","Help & support","Get answers"){helpCenter()}
  }
  gap(18);txt("Your household",18,navy,true);gap(5)
  accountRow("pin","Manage addresses",a.savedAddressLabel().ifBlank{"Add a service address"}){a.manageAddresses()}
  accountRow("payment","Manage payment methods",a.preferredPaymentLabel()){a.managePaymentMethods()}
  accountRow("heart","Saved services","Browse your favourites"){go("Saved")}
  accountRow("star","My ratings","Reviews from completed bookings"){myRatings()}
  gap(18);txt("Account settings",18,navy,true);gap(5)
  accountRow("pin","Service area",prefs.getString("area","").orEmpty().ifBlank{"Choose a town"}){location()}
  accountRow("person","Manage profile","Account and email verification"){a.accountAuth.open()}
  accountRow("grid","Plans, wallet & gift cards","Not available in this demo"){
   AlertDialog.Builder(a).setTitle("Plans, wallet & gift cards").setMessage("Live subscriptions, wallet balances, rewards and gift cards are not available. No credits or money are stored in Rural Company.").setPositiveButton("Close",null).show()
  }
  accountRow("settings","Admin dashboard","Partner approvals · administrator only"){a.openAdmin()}
  accountRow("settings","Connection settings",a.bookingModeLabel()){go("Connect")}
  gap(16)
  txt("App settings",18,navy,true);gap(5)
  accountRow("settings","Check for updates","Rural Company · "+a.updater.versionName()){a.updater.check()}
  if(a.verified)accountRow("person","End test session","Clear the demo cart"){a.verified=false;a.coupon="";a.cart.clear();a.address="";go("Home")}
  gap(10);txt(if(a.liveMode())"Real visits and payment after service, when enabled by the administrator." else if(a.firebaseMode())"Cloud test bookings and simulated payments. No real visits." else "Demo bookings and payments only. Use sample details.",13,muted);gap(10)
 }
 fun bottom(root:LinearLayout,total:Int)=with(root){
  val count=a.cart.values.sum()
  if(count>0&&a.tab !in listOf("Cart","Jobs","Connect","Account")){
   box{pad(14,6);action("$count "+(if(count==1)"item" else "items")+"   ·   ₹$total       View cart   →"){go("Cart")}}
  }
  box(true){
   background=card(white,0);elevation=dp(3).toFloat();pad(4,5)
   val tabs=listOf("Home","Services","Jobs","Cart","Account")
   tabs.forEachIndexed{i,t->
    val active=a.tab==t||(t=="Services"&&a.tab in listOf("Search","Detail","Ac","AcOptions","Electrical","RepairTrade"))
    val color=if(active)teal else muted
    box(false,0,1f){
     gravity=Gravity.CENTER;pad(0,7)
     if(active)background=shape(mint,12)
     pic("ic_"+listOf("home","grid","calendar","bag","person")[i],22,22,0,color)
     gap(5);txt(listOf("Home","Services","Bookings","Cart","Account")[i],12,color,active)
     tap{group=-1;term="";go(t);if(t=="Jobs")a.request()}
    }
   }
  }
 }
}



