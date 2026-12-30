package rc
import org.json.*
import java.time.*
import java.util.UUID

// Single-device test account. The customer app owns this state.
object Demo {
 fun initial():JSONObject {
  val services=JSONArray()
  listOf("AC cleaning:499","Bathroom cleaning:399","Electrician visit:149","Plumber visit:149","Water pump inspection:249","Solar panel cleaning:349","Tractor inspection:499","Carpenter visit:199","Haircut:199","Pest control:799","Painting estimate:149","Inverter inspection:199","Salon facial:699","Spa at home:999","Kitchen cleaning:649","Sofa cleaning:499","Full home cleaning:2499","Water purifier installation:599","Smart lock installation:749","Hair styling:449").forEachIndexed { i,row ->
   services.put(JSONObject().put("id",i+1).put("name",row.substringBefore(":")).put("price",row.substringAfter(":").toInt()))
  }
  return JSONObject().put("services",services).put("jobs",JSONArray())
 }
 fun apply(state:JSONObject,path:String,q:JSONObject,partner:Boolean):JSONObject {
  if(state.getJSONArray("services").length()<20)state.put("services",initial().getJSONArray("services"))
  val jobs=state.getJSONArray("jobs")
  val all=(0 until jobs.length()).map{jobs.getJSONObject(it)}
  when(path){
   "state" -> return state
   "jobs" -> {
    require(!partner)
    val slot=q.getString("slot")
    require(LocalDateTime.parse(slot)>LocalDateTime.now(ZoneId.of("Asia/Kolkata")))
    require(all.none{it.getString("id")==q.getString("id") || (it.getString("slot")==slot && it.getString("status")!="CANCELLED")}){"Slot taken. Choose another time."}
    require(q.getString("payment")!="DECLINE"){"Test payment declined"}
    require(q.getString("address").trim().length in 5..200)
    var total=0
    val cart=q.getJSONObject("cart")
    require(cart.length()>0)
    val lines=cart.keys().asSequence().map{key->
     val s=state.getJSONArray("services").getJSONObject(key.toInt()-1)
     val n=cart.getInt(key)
     require(n in 1..9)
     total+=n*s.getInt("price")
     s.getString("name")+" × "+n
    }.joinToString()
    val coupon=q.optString("coupon","")
    require(coupon.isEmpty()||coupon=="RURAL10")
    if(coupon=="RURAL10") total-=minOf(200,total/10)
    jobs.put(q.put("status","OPEN").put("total",total).put("items",lines))
   }
   else -> {
    val (_,id,to)=path.split("/")
    val job=all.first{it.getString("id")==id}
    val from=job.getString("status")
    if(partner) require(mapOf("OPEN" to "ACCEPTED","ACCEPTED" to "STARTED","STARTED" to "DONE")[from]==to)
    else require(to=="CANCELLED"&&from=="OPEN")
    if(to=="CANCELLED"&&job.getString("payment")=="TEST")job.put("payment","TEST_REFUNDED")
    job.put("status",to)
   }
  }
  return state
 }
}
