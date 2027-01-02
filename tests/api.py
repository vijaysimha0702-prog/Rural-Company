import urllib.request as u,urllib.error as e,uuid,json,datetime,concurrent.futures,os
def call(path,role='CUSTOMER',data=None,expected=200):
 req=u.Request('http://127.0.0.1:8080/api/'+path, None if data is None else json.dumps(data).encode(),{'Content-Type':'application/json','X-Key':os.getenv(role+'_TOKEN','invalid')})
 try:
  with u.build_opener(u.ProxyHandler({})).open(req) as r: status,body=r.status,r.read()
 except e.HTTPError as err: status,body=err.code,err.read()
 assert status==expected,(path,status,body)
 return json.loads(body) if body else {}
def run():
 slot=(datetime.date.today()+datetime.timedelta(days=10)).isoformat()+'T09:00'
 q=dict(id=str(uuid.uuid4()),address='Demo Village 1',cart={'1':2,'3':1},slot=slot,payment='TEST',noCall=True)
 call('state','INVALID',expected=403)
 call('price/1/500','PARTNER',{},403)
 call('price/1/500','ADMIN',{})
 catalog=call('state')['services']
 assert len(catalog)==200 and next(x for x in catalog if x['id']==101)['price']==1150
 call('jobs',data=dict(q,payment='DECLINE'),expected=402)
 call('jobs',data=dict(q,cart={'1':-1}),expected=400)
 call('jobs',data=dict(q,latitude=12.0),expected=400)
 call('jobs',data=dict(q,latitude=91.0,longitude=77.0),expected=400)
 call('jobs',data=dict(q,paymentMethod='CASH'),expected=400)
 assert call('jobs',data=q)['total']==1228
 call('jobs',data=q,expected=409)
 call('jobs',data=dict(q,id=str(uuid.uuid4())),expected=409)
 call('jobs/'+q['id']+'/CANCELLED',data={})
 assert call('state')['jobs'][0]['payment']=='TEST_REFUNDED'
 q['id']=str(uuid.uuid4())
 q.update(latitude=12.0,longitude=77.0,paymentMethod='PHONEPE',customerName='Sample Customer',customerMobile='9000000000')
 call('jobs',data=dict(q,customerMobile='123'),expected=400)
 call('jobs',data=dict(q,coupon='INVALID'),expected=400)
 assert call('jobs',data=dict(q,coupon='RURAL10'))['total']==1114
 job=next(j for j in call('state','PARTNER')['jobs'] if j['id']==q['id'])
 assert job['address']=='' and job['latitude'] is None and job['longitude'] is None and job['customerName'] is None and job['customerMobile'] is None
 path='jobs/'+q['id']+'/'
 call(path+'ACCEPTED','CUSTOMER',{},403)
 call(path+'DONE','PARTNER',{},409)
 def accept(_):
  try: call(path+'ACCEPTED','PARTNER',{});return True
  except AssertionError as err:
   assert err.args[0][1]==409
   return False
 with concurrent.futures.ThreadPoolExecutor(8) as pool: assert sum(pool.map(accept,range(8)))==1
 job=next(j for j in call('state','PARTNER')['jobs'] if j['id']==q['id'])
 assert job['address']==q['address'] and job['latitude']==12.0 and job['longitude']==77.0 and job['paymentMethod']=='PHONEPE' and job['customerName']=='Sample Customer' and job['customerMobile']=='+919000000000'
 new_slot=(datetime.date.today()+datetime.timedelta(days=11)).isoformat()+'T12:00'
 call(path+'RESCHEDULE','CUSTOMER',{'slot':new_slot})
 assert any(j['id']==q['id'] and j['slot']==new_slot and j['noCall'] for j in call('state')['jobs'])
 call(path+'STARTED','PARTNER',{})
 call(path+'DONE','PARTNER',{})
 call(path+'RATE','CUSTOMER',{'rating':5})
 call(path+'RATE','CUSTOMER',{'rating':1},409)
 assert any(j['id']==q['id'] and j['rating']==5 for j in call('state')['jobs'])
 assert any(j['status']=='DONE' for j in call('state','ADMIN')['jobs'])
 for i,method in enumerate(['CRED','SAMSUNG_PAY','AMAZON_PAY_WALLET','MOBIKWIK_WALLET','LAZYPAY']):
  mock=dict(q,id=str(uuid.uuid4()),slot=(datetime.date.today()+datetime.timedelta(days=12+i)).isoformat()+'T09:00',paymentMethod=method)
  call('jobs',data=mock)
  stored=next(j for j in call('state','PARTNER')['jobs'] if j['id']==mock['id'])
  assert stored['paymentMethod']==method and stored['payment']=='TEST'
  call('jobs/'+mock['id']+'/CANCELLED',data={})
 purifier=dict(q,id=str(uuid.uuid4()),slot=(datetime.date.today()+datetime.timedelta(days=18)).isoformat()+'T12:00',cart={'258':1,'263':2},paymentMethod='UPI',coupon='RURAL10')
 assert call('jobs',data=purifier)['total']==1301
 path='jobs/'+purifier['id']+'/'
 job=next(j for j in call('state','PARTNER')['jobs'] if j['id']==purifier['id'])
 assert 'Under-counter purifier fitting' in job['items'] and 'Air purifier filter cleaning' in job['items'] and job['address']==''
 for action in ['ACCEPTED','STARTED','DONE']: call(path+action,'PARTNER',{})
 assert any(j['id']==purifier['id'] and j['status']=='DONE' and j['total']==1301 for j in call('state')['jobs'])
 print('PASS purifier variants, quantity, coupon and partner lifecycle')
 print('PASS additional UPI/wallet/pay-later simulation variants')
 print('PASS roles, pricing, payment decline/refund, quantities, duplicate/slot conflict, cancel, 8-way acceptance race, completion')
if __name__=='__main__':run()
