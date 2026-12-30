import rc.Demo
import org.json.*
fun main(){
 check(rc.categories.flatMap{it.services}.sorted()==(1..20).toList())
 check(rc.matchesService(4,"Plumber visit","tap"))
 check(rc.matchesService(5,"Water pump inspection","borewell"))
 check(!rc.matchesService(5,"Water pump inspection","salon"))
 println("PASS category mapping and search")
 check(rc.descriptions.size==20)
 val state=Demo.initial()
 fun book()=JSONObject("""{"id":"one","address":"Test town","slot":"2099-01-01T12:00","cart":{"1":2},"payment":"TEST"}""")
 check(runCatching{Demo.apply(state,"jobs",book(),true)}.isFailure)
 val discount=Demo.apply(Demo.initial(),"jobs",book().put("coupon","RURAL10"),false)
 check(discount.getJSONArray("jobs").getJSONObject(0).getInt("total")==899)
 Demo.apply(state,"jobs",book(),false)
 check(state.getJSONArray("jobs").getJSONObject(0).getInt("total")==998)
 check(runCatching{Demo.apply(state,"jobs",book(),false)}.isFailure)
 check(runCatching{Demo.apply(state,"jobs/one/DONE",JSONObject(),true)}.isFailure)
 for(step in listOf("ACCEPTED","STARTED","DONE"))Demo.apply(state,"jobs/one/"+step,JSONObject(),true)
 check(state.getJSONArray("jobs").getJSONObject(0).getString("status")=="DONE")
 println("PASS offline demo pricing, roles, duplicates and transitions")
}
