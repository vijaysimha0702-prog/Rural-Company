package rc;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import static org.springframework.http.HttpStatus.*;

@SpringBootApplication
@RestController
@RequestMapping("/api")
public class App implements CommandLineRunner {
 public static void main(String[] args){ SpringApplication.run(App.class,args); }
 final JdbcTemplate db;
 final Logger log=LoggerFactory.getLogger(App.class);
 final Map<String,String> roles=new HashMap<>();
 App(JdbcTemplate db){ this.db=db; }
 public void run(String...args){
  for(String role:List.of("CUSTOMER","PARTNER","ADMIN")){
   String token=System.getenv(role+"_TOKEN");
   if(token==null||token.length()<16||roles.put(token,role)!=null)
    throw new IllegalStateException("Set three distinct role tokens of 16+ characters");
  }
  {
   int i=0;
   for(String line:List.of("AC cleaning:499","Bathroom cleaning:399","Electrician visit:149","Plumber visit:149","Water pump inspection:249","Solar panel cleaning:349","Tractor inspection:499","Carpenter visit:199","Haircut:199","Pest control:799","Painting estimate:149","Inverter inspection:199","Salon facial:699","Spa at home:999","Kitchen cleaning:649","Sofa cleaning:499","Full home cleaning:2499","Water purifier installation:599","Smart lock installation:749","Hair styling:449")){
    String[] s=line.split(":");
    i++;
    if(db.queryForObject("select count(*) from services where id=?",Integer.class,i)==0)
     db.update("insert into services values(?,?,?)",i,s[0],Integer.parseInt(s[1]));
   }
  }
 }
 void auth(String key,String...allowed){
  String role=roles.get(key);
  if(role==null||!Arrays.asList(allowed).contains(role)){
   log.warn("Access denied for role {}",role);
   throw new ResponseStatusException(FORBIDDEN);
  }
 }
 record Service(int id,String name,int price){}
 record Request(String id,Map<Integer,Integer> cart,String address,String slot,String payment,String coupon){}
 record Job(String id,String items,String address,String slot,int total,String status,String payment){}
 List<Service> catalog(){
  return db.query("select * from services order by id",(r,i)->new Service(r.getInt(1),r.getString(2),r.getInt(3)));
 }
 @GetMapping("/state")
 public Map<String,Object> state(@RequestHeader("X-Key") String key){
  auth(key,"ADMIN","CUSTOMER","PARTNER");
  return Map.of("services",catalog(),"jobs",db.query("select * from jobs order by slot",(r,i)->new Job(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getInt(5),r.getString(6),r.getString(7))));
 }
 void check(boolean ok){ if(!ok)throw new ResponseStatusException(BAD_REQUEST); }
 @PostMapping("/jobs")
 @Transactional
 public Map<String,Object> book(@RequestHeader("X-Key") String key,@RequestBody Request q){
  auth(key,"CUSTOMER");
  check(q.id()!=null&&q.id().matches("[a-f0-9-]{36}")&&q.cart()!=null&&!q.cart().isEmpty());
  check(q.address()!=null&&q.address().trim().length()>=5&&q.address().length()<=200);
  check("CASH".equals(q.payment())||"TEST".equals(q.payment())||"DECLINE".equals(q.payment()));
  check(q.slot()!=null&&q.slot().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T(09|12|16):00"));
  try{check(LocalDateTime.parse(q.slot()).isAfter(LocalDateTime.now(ZoneId.of("Asia/Kolkata"))));}
  catch(java.time.DateTimeException ex){throw new ResponseStatusException(BAD_REQUEST);}
  var services=catalog().stream().collect(Collectors.toMap(Service::id,s->s));
  int sum=0; var lines=new StringJoiner(", ");
  for(var e:q.cart().entrySet()){
   Service s=services.get(e.getKey()); Integer n=e.getValue();
   check(s!=null&&n!=null&&n>0&&n<=9);
   sum+=s.price()*n; lines.add(s.name()+" × "+n);
  }
  if(q.coupon()!=null&&!q.coupon().isBlank()){
   check("RURAL10".equals(q.coupon()));
   sum-=Math.min(200,sum/10);
  }
  if("DECLINE".equals(q.payment())){
   log.info("Test payment declined id={}",q.id());
   throw new ResponseStatusException(PAYMENT_REQUIRED);
  }
  try{
   db.update("insert into jobs values(?,?,?,?,?,?,?,?)",q.id(),lines.toString(),q.address(),q.slot(),sum,"OPEN",q.payment(),q.slot());
  }catch(DuplicateKeyException e){log.warn("Booking conflict id={}",q.id());throw new ResponseStatusException(CONFLICT);}
  log.info("Booked id={} amount={} mode={}",q.id(),sum,q.payment());
  return Map.of("id",q.id(),"total",sum);
 }
 @PostMapping("/jobs/{id}/{action}")
 public void change(@RequestHeader("X-Key") String key,@PathVariable String id,@PathVariable String action){
  boolean cancel=action.equals("CANCELLED");
  if(cancel)auth(key,"CUSTOMER","ADMIN");else auth(key,"PARTNER");
  String from=switch(action){
   case "ACCEPTED","CANCELLED"->"OPEN";
   case "STARTED"->"ACCEPTED";
   case "DONE"->"STARTED";
   default->throw new ResponseStatusException(BAD_REQUEST);
  };
  int n=db.update("update jobs set status=?,active_slot=case when ?='CANCELLED' then null else slot end,payment=case when ?='CANCELLED' and payment='TEST' then 'TEST_REFUNDED' else payment end where id=? and status=?",action,action,action,id,from);
  log.info("role={} id={} action={} updated={}",roles.get(key),id,action,n);
  if(n!=1)throw new ResponseStatusException(CONFLICT);
 }
 @PostMapping("/price/{id}/{price}")
 public void price(@RequestHeader("X-Key") String key,@PathVariable int id,@PathVariable int price){
  auth(key,"ADMIN");check(price>0&&price<=100000);
  check(db.update("update services set price=? where id=?",price,id)==1);
  log.info("Price change service={} price={}",id,price);
 }
}
