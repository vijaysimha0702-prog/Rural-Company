package rc

data class Category(val title:String,val services:List<Int>)
val categories=listOf(
 Category("Cleaning",listOf(2,10)),
 Category("AC care",listOf(1)),
 Category("Repairs",listOf(3,4,8,12)),
 Category("Painting",listOf(11)),
 Category("Grooming",listOf(9)),
 Category("Farm care",listOf(7)),
 Category("Solar",listOf(6)),
 Category("Pumps",listOf(5))
)
val descriptions=listOf(
 "Indoor unit and filter cleaning. Gas refills and repairs are separate.",
 "Cleaning for one bathroom, including tiles, basin, taps and toilet.",
 "Diagnosis of one electrical issue. Materials and repair labour are separate.",
 "A visit to inspect a leaking tap, drain or fitting. Parts are separate.",
 "Motor and water flow inspection for one pump. Repairs are separate.",
 "Surface cleaning for accessible rooftop solar panels.",
 "A basic on-site inspection of one tractor. No parts included.",
 "Assessment of one door, cabinet or furniture repair. Materials are separate.",
 "A haircut and basic styling for one person at home.",
 "An assessment and basic pest treatment for one room.",
 "Room measurements and a paint estimate. Painting is quoted separately.",
 "A check of one inverter and battery. Replacement parts are separate."
)
fun matchesService(id:Int,name:String,term:String):Boolean {
 val tags=listOf("air conditioner cooling","washroom toilet tiles","fan wiring lights","tap water pipe leak","motor borewell","roof panels","agriculture machinery","wood door furniture","salon hair barber","bugs spray","wall colour","power battery")
 val words=name+" "+categories.firstOrNull{id in it.services}?.title.orEmpty()+" "+tags.getOrNull(id-1).orEmpty()
 return term.trim().split(" ").all{words.contains(it,true)}
}
