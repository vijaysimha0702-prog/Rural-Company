package rc
import org.json.*
import java.time.*
import java.util.UUID

// Single-device test account. The customer app owns this state.
object Demo {
 fun initial():JSONObject {
  val services=JSONArray()
  catalog.forEach { item ->
   services.put(JSONObject().put("id",item.id).put("name",item.name).put("price",item.price))
  }
  return JSONObject().put("services",services).put("jobs",JSONArray())
 }
 fun validSlot(slot:String)=runCatching{
  slot.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}T(09|12|16):00"))&&LocalDateTime.parse(slot)>LocalDateTime.now(ZoneId.of("Asia/Kolkata"))
 }.getOrDefault(false)
 fun apply(state:JSONObject,path:String,q:JSONObject,partner:Boolean):JSONObject {
  if(state.getJSONArray("services").length()!=catalog.size)state.put("services",initial().getJSONArray("services"))
  val jobs=state.getJSONArray("jobs")
  val all=(0 until jobs.length()).map{jobs.getJSONObject(it)}
  when(path){
   "state" -> return state
   "jobs" -> {
    require(!partner)
    val slot=q.getString("slot")
    require(validSlot(slot))
    require(all.none{it.getString("id")==q.getString("id") || (it.getString("slot")==slot && it.getString("status")!="CANCELLED")}){"Slot taken. Choose another time."}
    require(q.getString("payment")!="DECLINE"){"Test payment declined"}
    require(q.getString("address").trim().length in 5..200)
    var total=0
    val cart=q.getJSONObject("cart")
    require(cart.length()>0)
    val lines=cart.keys().asSequence().map{key->
     val items=state.getJSONArray("services")
     val s=(0 until items.length()).map{items.getJSONObject(it)}.firstOrNull{it.getInt("id")==key.toInt()}?:error("Unknown service")
     val n=cart.getInt(key)
     require(n in 1..9)
     total+=n*s.getInt("price")
     s.getString("name")+" × "+n
    }.joinToString()
    val coupon=q.optString("coupon","")
    require(coupon.isEmpty()||coupon=="RURAL10")
    if(coupon=="RURAL10") total-=minOf(200,total/10)
    total+=DEMO_FEE
    jobs.put(q.put("status","OPEN").put("total",total).put("items",lines))
   }
   else -> {
    val (_,id,to)=path.split("/")
    val job=all.first{it.getString("id")==id}
    val from=job.getString("status")
    if(to=="RESCHEDULE"){
     require(!partner&&from in listOf("OPEN","ACCEPTED"))
     val slot=q.getString("slot");require(validSlot(slot))
     require(all.none{it.getString("id")!=id&&it.getString("slot")==slot&&it.getString("status")!="CANCELLED"}){"Slot taken. Choose another time."}
     job.put("slot",slot)
     return state
    }
    if(to=="RATE"){
     require(!partner&&from=="DONE"&&!job.has("rating"))
     val rating=q.getInt("rating");require(rating in 1..5)
     job.put("rating",rating);return state
    }
    if(partner) require(mapOf("OPEN" to "ACCEPTED","ACCEPTED" to "STARTED","STARTED" to "DONE")[from]==to)
    else require(to=="CANCELLED"&&from in listOf("OPEN","ACCEPTED"))
    if(to=="CANCELLED"&&job.getString("payment")=="TEST")job.put("payment","TEST_REFUNDED")
    job.put("status",to)
   }
  }
  return state
 }
}

