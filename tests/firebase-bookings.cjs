const fs = require('fs');
const assert = require('node:assert/strict');
const { initializeTestEnvironment, assertSucceeds, assertFails } = require('@firebase/rules-unit-testing');
const { ref, set, get, update, query, orderByChild, equalTo, serverTimestamp, runTransaction } = require('firebase/database');

(async()=>{
 const env=await initializeTestEnvironment({projectId:'demo-rural-company',database:{rules:fs.readFileSync('firebase/database.rules.json','utf8')}});
 try {
  const customer=env.authenticatedContext('customer',{email:'customer@example.test'}).database();
  const other=env.authenticatedContext('other',{email:'other@example.test'}).database();
  const partner=env.authenticatedContext('partner',{email:'partner@example.test'}).database();
  const rival=env.authenticatedContext('rival',{email:'rival@example.test'}).database();
  const admin=env.authenticatedContext('admin',{email:'admin@example.test'}).database();
  const guest=env.unauthenticatedContext().database();
  await env.withSecurityRulesDisabled(async ctx=>{
   const db=ctx.database(); const users={};
   for(const id of ['customer','other','partner','rival'])users[id]={name:'Sample User',email:id+'@example.test',mobile:'+919000000000',town:'Sample Town',createdAt:1,updatedAt:1};
   await set(ref(db,'users'),users);
   await set(ref(db,'partners'),{partner:true,rival:true});
   await set(ref(db,'admins/admin'),true);
  });
  const id='00000000-0000-4000-8000-000000000001';
  const q='bookingQueue/'+id,d='bookingDetails/'+id;
  const row={id,customerUid:'customer',partnerUid:'',status:'OPEN',slot:'2099-01-01T09:00',items:'Sample AC visit × 1',total:299,payment:'TEST',paymentMethod:'UPI',noCall:false,createdAt:serverTimestamp(),updatedAt:serverTimestamp(),acceptedAt:0,startedAt:0,completedAt:0,cancelledAt:0,ratedAt:0,rating:0,rescheduleCount:0};
  const detail={customerUid:'customer',customerName:'Sample Customer',customerMobile:'+919000000000',address:'12 Sample Street, SampleTown 515001',latitude:12,longitude:77,cartJson:'{"1":1}'};
  await assertFails(set(ref(customer,q),row)); // no orphan summary
  await assertFails(set(ref(customer,d),detail)); // no orphan details
  await assertSucceeds(update(ref(customer),{[q]:row,[d]:detail}));
  await assertFails(get(ref(guest,'bookingQueue')));
  await assertFails(get(ref(other,q)));
  await assertFails(get(ref(other,d)));
  await assertFails(get(ref(partner,d)));
  await assertFails(get(ref(rival,d)));
  await assertSucceeds(get(query(ref(partner,'bookingQueue'),orderByChild('status'),equalTo('OPEN'))));
  await assertFails(get(query(ref(other,'bookingQueue'),orderByChild('status'),equalTo('OPEN'))));
  await assertSucceeds(get(query(ref(customer,'bookingQueue'),orderByChild('customerUid'),equalTo('customer'))));
  await assertFails(get(ref(partner,'bookingQueue')));
  await assertFails(set(ref(other,'partners/other'),true));
  await assertSucceeds(set(ref(other,'partnerApplications/other'),{email:'other@example.test',requestedAt:serverTimestamp()}));
  await assertFails(update(ref(other,q),{status:'ACCEPTED',partnerUid:'other',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(get(ref(other,'partnerApplications')));
  await assertFails(get(ref(other,'partners')));
  await assertFails(set(ref(other,'admins/other'),true));
  await assertFails(set(ref(admin,'admins/other'),true));
  await assertSucceeds(get(ref(admin,'partnerApplications')));
  await assertSucceeds(get(ref(admin,'partners')));
  await assertFails(set(ref(admin,'partners/customer'),true)); // no application
  await assertFails(set(ref(other,'partners/other'),false));
  await assertSucceeds(set(ref(admin,'partners/other'),false));
  assert.equal((await get(ref(other,'partners/other'))).val(),false);
  await assertFails(update(ref(other,q),{status:'ACCEPTED',partnerUid:'other',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(set(ref(admin,'partners/other'),true)); // reconsider rejection
  await assertFails(set(ref(admin,'partners/other'),false)); // no uncontrolled revocation
  await assertFails(set(ref(admin,'partners/other'),null));
  await assertFails(get(ref(admin,d))); // admin has no access to booking PII
  await assertFails(update(ref(partner,q),{status:'ACCEPTED',partnerUid:'rival',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(update(ref(partner,q),{status:'ACCEPTED',partnerUid:'partner',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp(),total:1}));
  const accept = (db,uid)=>update(ref(db,q),{status:'ACCEPTED',partnerUid:uid,acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()});
  const results=await Promise.allSettled([accept(partner,'partner'),accept(rival,'rival')]);
  assert.equal(results.filter(x=>x.status==='fulfilled').length,1);
  const accepted=(await get(ref(customer,q))).val();
  const winner=accepted.partnerUid==='partner'?partner:rival, loser=winner===partner?rival:partner;
  assert.equal((await assertSucceeds(get(ref(winner,d)))).val().address,detail.address);
  await assertFails(get(ref(loser,d)));
  await assertFails(update(ref(winner,d),{address:'Forged address'}));
  await assertFails(update(ref(loser,q),{status:'STARTED',startedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(customer,q),{slot:'2099-01-02T12:00',rescheduleCount:1,updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(winner,q),{status:'STARTED',startedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(winner,q),{status:'DONE',completedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(customer,q),{rating:5,ratedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(update(ref(customer,q),{rating:1,ratedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(set(ref(customer,q),null));
  const id2='00000000-0000-4000-8000-000000000002', q2='bookingQueue/'+id2,d2='bookingDetails/'+id2;
  await assertSucceeds(update(ref(customer),{[q2]:{...row,id:id2},[d2]:detail}));
  await assertSucceeds(update(ref(customer,q2),{status:'CANCELLED',payment:'TEST_REFUNDED',cancelledAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(update(ref(partner,q2),{status:'ACCEPTED',partnerUid:'partner',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  // Every supported mock method stays in the test queue, persists and is visible to an approved partner.
  for(const [i,method] of ['UPI','GPAY','PHONEPE','PAYTM','CREDIT_CARD','DEBIT_CARD','WALLET','NET_BANKING','PAY_LATER','CRED','SAMSUNG_PAY','AMAZON_PAY_WALLET','MOBIKWIK_WALLET','LAZYPAY','CASH'].entries()){
   const mid='00000000-0000-4000-8000-'+String(100+i).padStart(12,'0');
   const mq='bookingQueue/'+mid, md='bookingDetails/'+mid;
   const mode=method==='CASH'?'CASH':'TEST';
   const mock={...row,id:mid,payment:mode,paymentMethod:method};
   await assertSucceeds(update(ref(customer),{[mq]:mock,[md]:detail}));
   const stored=(await assertSucceeds(get(ref(partner,mq)))).val();
   assert.equal(stored.payment,mode);assert.equal(stored.paymentMethod,method);assert.equal(stored.total,row.total);
   await assertFails(update(ref(partner,mq),{paymentMethod:'DIRECT_UPI',updatedAt:serverTimestamp()}));
   await assertSucceeds(update(ref(partner,mq),{status:'ACCEPTED',partnerUid:'partner',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
   const assigned=(await assertSucceeds(get(ref(partner,mq)))).val();
   assert.equal(assigned.payment,mode);assert.equal(assigned.paymentMethod,method);
   await assertSucceeds(update(ref(customer,mq),{status:'CANCELLED',payment:mode==='TEST'?'TEST_REFUNDED':mode,cancelledAt:serverTimestamp(),updatedAt:serverTimestamp()}));
   assert.equal((await assertSucceeds(get(ref(partner,mq)))).val().payment,mode==='TEST'?'TEST_REFUNDED':mode);
   if(mode==='TEST')await assertFails(update(ref(customer),{['liveBookingQueue/'+mid]:mock,['liveBookingDetails/'+mid]:detail}));
  }
  console.log('PASS payment variants, simulated refund, partner visibility and live queue rejection');
  const address={house:'12 Sample Street',town:'SampleTown',landmark:'',postal:'515001',address:detail.address,latitude:12,longitude:77};
  await assertSucceeds(set(ref(customer,'addresses/customer'),address));
  await assertFails(get(ref(other,'addresses/customer')));
  await assertFails(get(ref(winner,'addresses/customer')));
  await assertFails(set(ref(customer,'addresses/other'),address));
  await assertSucceeds(set(ref(customer,'addresses/customer'),null));
  // Direct UPI is gated by administrator config and only claimable after completed service.
  const id3='00000000-0000-4000-8000-000000000003', q3='bookingQueue/'+id3,d3='bookingDetails/'+id3,p3='upiClaims/'+id3;
  const direct={...row,id:id3,payment:'CASH',paymentMethod:'DIRECT_UPI',slot:'2099-01-03T09:00'};
  const cfg={vpa:'sample@bank',enabled:true};
  await assertFails(set(ref(customer,'upiConfig'),cfg));
  await assertFails(update(ref(customer),{[q3]:direct,[d3]:detail}));
  await assertSucceeds(set(ref(admin,'upiConfig'),cfg));
  await assertSucceeds(update(ref(customer),{[q3]:direct,[d3]:detail}));
  const claim={customerUid:'customer',amount:299,vpa:'sample@bank',reference:'123456789012',status:'PENDING',submittedAt:serverTimestamp()};
  await assertFails(set(ref(customer,p3),claim));
  await assertSucceeds(update(ref(partner,q3),{status:'ACCEPTED',partnerUid:'partner',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(partner,q3),{status:'STARTED',startedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(partner,q3),{status:'DONE',completedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(set(ref(other,p3),claim));
  await assertFails(set(ref(customer,p3),{...claim,amount:1}));
  await assertFails(set(ref(customer,p3),{...claim,status:'VERIFIED'}));
  await assertSucceeds(set(ref(customer,p3),claim));
  await assertFails(get(ref(other,p3)));
  await assertFails(update(ref(customer,p3),{status:'VERIFIED'}));
  await assertFails(update(ref(admin,p3),{status:'VERIFIED'})); // requires unique reference index
  await assertSucceeds(update(ref(admin),{[p3+'/status']:'VERIFIED','upiVerifiedRefs/123456789012':id3}));
  await assertFails(set(ref(admin,'upiVerifiedRefs/123456789012'),'another-booking'));
  assert.equal((await get(ref(customer,p3))).val().status,'VERIFIED');
  // Live service records must never be created or fetched through the test queue.
  const id4='00000000-0000-4000-8000-000000000004';
  const lq='liveBookingQueue/'+id4, ld='liveBookingDetails/'+id4, lp='liveUpiClaims/'+id4;
  const liveRow={...direct,id:id4};
  const launched={enabled:true,readyPartnerUid:''};
  await assertFails(set(ref(customer,'liveSettings'),launched));
  // With no partners and no launch setting, real cash requests may be saved.
  await env.withSecurityRulesDisabled(async ctx=>set(ref(ctx.database(),'partners'),null));
  const noPartnerId='00000000-0000-4000-8000-000000000007';
  const nq='liveBookingQueue/'+noPartnerId, nd='liveBookingDetails/'+noPartnerId;
  await assertSucceeds(update(ref(customer),{[nq]:{...liveRow,id:noPartnerId,paymentMethod:'CASH'},[nd]:detail}));
  assert.equal((await get(ref(customer,nq))).val().status,'OPEN');
  await assertFails(update(ref(partner,nq),{status:'ACCEPTED',partnerUid:'partner',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(get(ref(partner,nd)));
  await assertFails(set(ref(customer,'liveUpiClaims/'+noPartnerId),claim));
  await assertSucceeds(set(ref(admin,'liveSettings'),{enabled:false,readyPartnerUid:''}));
  await assertSucceeds(set(ref(admin,'liveSettings'),launched)); // resume without a partner
  await env.withSecurityRulesDisabled(async ctx=>set(ref(ctx.database(),'partners'),{partner:true,rival:true,other:true}));
  assert.equal((await assertSucceeds(get(ref(customer,'liveSettings/enabled')))).val(),true);
  await assertFails(get(ref(customer,'liveSettings')));
  await assertFails(update(ref(customer),{[lq]:{...liveRow,payment:'TEST',paymentMethod:'UPI'},[ld]:detail}));
  await assertFails(update(ref(customer),{[lq]:liveRow,[ld]:detail})); // separate UPI configuration
  await assertFails(set(ref(customer,'liveUpiConfig'),cfg));
  await assertSucceeds(set(ref(admin,'liveUpiConfig'),cfg));
  await assertFails(update(ref(customer),{[lq]:liveRow,[ld]:{...detail,customerMobile:''}}));
  await assertSucceeds(update(ref(customer),{[lq]:liveRow,[ld]:detail}));
  const cashId='00000000-0000-4000-8000-000000000006';
  const cq='liveBookingQueue/'+cashId, cd='liveBookingDetails/'+cashId;
  await assertSucceeds(update(ref(customer),{[cq]:{...liveRow,id:cashId,paymentMethod:'CASH'},[cd]:detail}));
  await assertSucceeds(update(ref(customer,cq),{status:'CANCELLED',cancelledAt:serverTimestamp(),updatedAt:serverTimestamp()}));

  const testRows=(await assertSucceeds(get(query(ref(customer,'bookingQueue'),orderByChild('customerUid'),equalTo('customer'))))).val();
  assert.equal(testRows[id4],undefined);
  const liveRows=(await assertSucceeds(get(query(ref(customer,'liveBookingQueue'),orderByChild('customerUid'),equalTo('customer'))))).val();
  assert.equal(liveRows[id],undefined);
  await assertFails(get(ref(partner,ld)));
  await assertFails(get(ref(other,ld)));
  await assertFails(set(ref(customer,lp),claim));
  await assertSucceeds(set(ref(admin,'liveSettings'),{enabled:false,readyPartnerUid:''}));
  const id5='00000000-0000-4000-8000-000000000005';
  await assertFails(update(ref(customer),{['liveBookingQueue/'+id5]:{...liveRow,id:id5,paymentMethod:'CASH'},['liveBookingDetails/'+id5]:detail}));
  // Existing visits continue even after new booking requests are paused.
  await assertSucceeds(update(ref(partner,lq),{status:'ACCEPTED',partnerUid:'partner',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(get(ref(partner,ld)));
  await assertSucceeds(update(ref(partner,lq),{status:'STARTED',startedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(partner,lq),{status:'DONE',completedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(set(ref(other,lp),claim));
  await assertSucceeds(set(ref(customer,lp),claim));
  await assertFails(update(ref(customer,lp),{status:'VERIFIED'}));
  await assertFails(update(ref(admin,lp),{status:'VERIFIED'}));
  await assertSucceeds(update(ref(admin),{[lp+'/status']:'VERIFIED','liveUpiVerifiedRefs/123456789012':id4}));
  assert.equal((await get(ref(customer,lp))).val().status,'VERIFIED');
  // Real checkout uses an opt-in advance method & immutable recipient, not the simulated queue.
  await assertSucceeds(set(ref(admin,'liveSettings'),launched));
  const aid='00000000-0000-4000-8000-000000000201';
  const aq='liveBookingQueue/'+aid, ad='liveBookingDetails/'+aid, ap='liveUpiClaims/'+aid;
  const advanceRow={...liveRow,id:aid,paymentMethod:'PHONEPE_ADVANCE',paymentRecipient:cfg.vpa};
  await assertFails(update(ref(customer),{[aq]:advanceRow,[ad]:detail})); // not explicitly enabled
  await assertFails(set(ref(customer,'liveUpiConfig'),{...cfg,advanceEnabled:true}));
  await assertFails(set(ref(admin,'liveUpiConfig'),{...cfg,enabled:false,advanceEnabled:true}));
  await assertSucceeds(set(ref(admin,'liveUpiConfig'),{...cfg,advanceEnabled:true}));
  await assertFails(update(ref(customer),{[aq]:{...advanceRow,paymentRecipient:'wrong@bank'},[ad]:detail}));
  await assertFails(update(ref(customer),{[aq]:{...advanceRow,paymentRecipient:null},[ad]:detail}));
  await assertFails(update(ref(customer),{['bookingQueue/'+aid]:advanceRow,['bookingDetails/'+aid]:detail}));
  await assertSucceeds(update(ref(customer),{[aq]:advanceRow,[ad]:detail}));
  const attempt=()=>update(ref(partner,aq),{status:'ACCEPTED',partnerUid:'partner',acceptedAt:serverTimestamp(),updatedAt:serverTimestamp()});
  await assertFails(attempt());
  await assertFails(get(ref(partner,ap))); // no bank reference exposed
  assert.equal((await assertSucceeds(get(ref(partner,ap+'/status')))).val(),null);
  const advanceClaim={...claim,reference:'987654321012'};
  await assertFails(set(ref(other,ap),advanceClaim));
  await assertFails(set(ref(customer,ap),{...advanceClaim,amount:1}));
  await assertFails(set(ref(customer,ap),{...advanceClaim,vpa:'wrong@bank'}));
  await assertFails(set(ref(customer,ap),{...advanceClaim,status:'VERIFIED'}));
  await assertSucceeds(set(ref(customer,ap),advanceClaim));
  assert.equal((await assertSucceeds(get(ref(partner,ap+'/status')))).val(),'PENDING');
  await assertFails(attempt());
  await assertFails(update(ref(customer,ap),{status:'VERIFIED'}));
  await assertFails(update(ref(admin,ap),{status:'VERIFIED'})); // needs atomic uniqueness index
  await assertSucceeds(update(ref(admin),{[ap+'/status']:'VERIFIED','liveUpiVerifiedRefs/987654321012':aid}));
  assert.equal((await assertSucceeds(get(ref(partner,ap+'/status')))).val(),'VERIFIED');
  await assertSucceeds(attempt());
  await assertSucceeds(update(ref(partner,aq),{status:'STARTED',startedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(update(ref(partner,aq),{status:'DONE',completedAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertFails(set(ref(customer,ap),{...advanceClaim,reference:'987654321013'})); // cannot pay again via record
  // Cancelled request preserves evidence and allows late submission for manual refund reconciliation.
  const cid='00000000-0000-4000-8000-000000000202';
  const caq='liveBookingQueue/'+cid,cad='liveBookingDetails/'+cid,cap='liveUpiClaims/'+cid;
  await assertSucceeds(update(ref(customer),{[caq]:{...advanceRow,id:cid},[cad]:detail}));
  await assertSucceeds(update(ref(customer,caq),{status:'CANCELLED',cancelledAt:serverTimestamp(),updatedAt:serverTimestamp()}));
  await assertSucceeds(set(ref(admin,'liveUpiConfig'),{...cfg,vpa:'new@bank',advanceEnabled:false}));
  await assertSucceeds(set(ref(customer,cap),{...advanceClaim,reference:'987654321014'}));
  assert.equal((await get(ref(customer,cap))).val().vpa,cfg.vpa);
  console.log('PASS advance opt-in, immutable recipient, manual verification, partner gate and cancellation evidence');
  console.log('PASS separate live and test queues, no-partner requests and admin pause, contact requirement, live payments only, pause and continue existing visits');
  console.log('PASS cloud auth, atomic booking, owner privacy, partner approval, single acceptance, lifecycle, rating, address and direct UPI rules');
 }finally{await env.cleanup();}
})().catch(e=>{console.error(e);process.exit(1)});
