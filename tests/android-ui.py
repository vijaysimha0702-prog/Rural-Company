import os,re,subprocess,time,xml.etree.ElementTree as ET
package_prefix=os.environ.get('RC_PACKAGE_PREFIX','com.ruralcompany.preview')
def adb(*args):
 return subprocess.check_output(['adb',*args])
def find(text, scroll=False):
 for attempt in range(8 if scroll else 6):
  time.sleep(1)
  adb('shell','uiautomator','dump','/sdcard/s.xml')
  root=ET.fromstring(adb('exec-out','cat','/sdcard/s.xml'))
  nodes=list(root.iter('node'))
  # A cold emulator can show Pixel Launcher's ANR over the foreground app.
  # Dismiss only this unrelated system dialog; never dismiss Rural Company errors.
  if any("pixel launcher isn't responding" in e.get('text','').casefold() for e in nodes):
   close=next((e for e in nodes if e.get('text','').casefold()=='close app'),None)
   if close is not None:
    x,y,u,v=map(int,re.findall(r'\d+',close.get('bounds')))
    adb('shell','input','tap',str((x+u)//2),str((y+v)//2))
    print('Dismissed unrelated Pixel Launcher ANR')
    continue
  for e in nodes:
   if text.casefold() in e.get('text','').casefold() or text.casefold() in e.get('content-desc','').casefold():
    return [int(i) for i in re.findall(r'\d+',e.get('bounds'))]
  if scroll and attempt<7: adb("shell","input","swipe","540","1550","540","650","450")
 screenshot('failure')
 raise AssertionError(text)
def click(text, scroll=False):
 x,y,u,v=find(text,scroll)
 adb('shell','input','tap',str((x+u)//2),str((y+v)//2))
def screenshot(name):
 with open('screens/'+name+'.png','wb') as f:f.write(adb('exec-out','screencap','-p'))
find('Categories')
screenshot('home')
click('Appliances')
click('View details')
find('What’s included')
screenshot('detail')
# Select a multi-unit package from the service-specific options.
click('AC cleaning · 2 units',scroll=True)
find('What’s included')
find('₹1150')
click('Add to cart',scroll=True)
click('View cart')
find('Payment summary')
screenshot('cart')
click("Apply RURAL10")
find("Remove coupon")
# Confirm that the saved cart and coupon survive closing and reopening the app.
adb("shell","am","force-stop",f"{package_prefix}.app")
adb("shell","am","start","-W","-n",f"{package_prefix}.app/rc.Main")
find("Categories")
click("View cart")
find("Remove coupon")
click("Continue with mobile")
click("Get test code")
find("Verify demo code")
# Demo-only code rendered locally by the test build. No SMS or actual login.
tree=adb('exec-out','cat','/sdcard/s.xml').decode()
code=re.search(r'Test code: (\d{6})',tree).group(1)
click('Six-digit test code')
adb('shell','input','text',code)
if b'mInputShown=true' in adb('shell','dumpsys','input_method'):
 adb('shell','input','keyevent','4')
def exact_button(name):
 time.sleep(1)
 adb('shell','uiautomator','dump','/sdcard/s.xml')
 root=ET.fromstring(adb('exec-out','cat','/sdcard/s.xml'))
 for e in root.iter('node'):
  if e.get('text','').casefold()==name.casefold():
   x,y,u,v=map(int,re.findall(r'\d+',e.get('bounds')))
   adb('shell','input','tap',str((x+u)//2),str((y+v)//2))
   return
 screenshot('failure')
 raise AssertionError(name)
exact_button('Verify')
find("Service address")
click('House, village')
adb('shell','input','text','SampleTown')
if b'mInputShown=true' in adb('shell','dumpsys','input_method'):
 adb('shell','input','keyevent','4')
find("Step 1 of 4")
click("Continue to schedule")
find("Step 2 of 4")
screenshot("schedule")
click("Continue to payment")
find("Step 3 of 4")
click("Decline payment")
click("Review booking")
find("Step 4 of 4")
screenshot("review")
click("Edit address",scroll=True)
find("SampleTown")
click("Save address")
find("Step 4 of 4")
click("Confirm test booking")
find("Booking not confirmed",scroll=True)
click("Edit payment",scroll=True)
click("UPI · test")
click("Save payment")
find("Step 4 of 4")
click("Confirm test booking")
find("Test booking confirmed")
find("Awaiting partner")
screenshot("confirmed")
click("View bookings")
find("Awaiting partner")
adb('shell','am','start','-W','-n',f'{package_prefix}.partner/rc.Main')
find('Accept job')
screenshot('partner')
for step in ['Accept job','Start work','Complete']:
 click(step)
 exact_button('Confirm')
find('Completed')
adb('shell','am','start','-W','-n',f'{package_prefix}.app/rc.Main')
click('Bookings')
find('Completed')
screenshot('complete')
print('PASS both apps, saved cart and coupon after restart, multi-step checkout, address edit, declined payment retry, confirmation, partner acceptance, start and completion')

