package rc

data class Category(val title:String,val services:List<Int>)
val categories=listOf(
 Category("Cleaning",listOf(2,15,16,17,10)),
 Category("Appliances",listOf(1,18,19,12)),
 Category("Repairs",listOf(3,4,8)),
 Category("Painting",listOf(11)),
 Category("Beauty",listOf(9,13,14,20)),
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
 "A check of one inverter and battery. Replacement parts are separate.",
 "A basic facial with cleansing, mask and moisturiser. Specialty treatments are separate.",
 "A 60-minute relaxation session at home. Choose a quiet space for your visit.",
 "A single kitchen including counters, sink, hob and exterior cabinet surfaces. Interior shelves are separate.",
 "Surface vacuuming and spot cleaning for a three-seat fabric sofa. Excludes leather.",
 "Cleaning for a two-bedroom home, kitchen and two bathrooms. Excludes upholstery and exterior windows.",
 "Mounting and connection of one customer-supplied purifier. Device, plumbing alterations and accessories are extra.",
 "Fitting a compatible customer-supplied smart lock on one door. The lock and major door alterations are excluded.",
 "One dry hairstyle. Hair dye, extensions and chemical treatments are excluded."
)
fun matchesService(id:Int,name:String,term:String):Boolean {
 val tags=listOf("air conditioner cooling","washroom toilet tiles","fan wiring lights","tap water pipe leak","motor borewell","roof panels","agriculture machinery","wood door furniture","salon hair barber","bugs spray","wall colour","power battery")
 val words=name+" "+categories.firstOrNull{id in it.services}?.title.orEmpty()+" "+tags.getOrNull(id-1).orEmpty()
 return term.trim().split(" ").all{words.contains(it,true)}
}
