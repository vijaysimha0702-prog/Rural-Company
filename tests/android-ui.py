import os,re,subprocess,time,xml.etree.ElementTree as ET
package_prefix=os.environ.get('RC_PACKAGE_PREFIX','com.ruralcompany.preview')
def adb(*args):
 # Retry only read-only IME diagnostics after a transient ADB disconnect.
 if tuple(args)==('shell','dumpsys','input_method'):
  for attempt in range(3):
   try: return subprocess.check_output(['adb',*args],timeout=20)
   except (subprocess.CalledProcessError,subprocess.TimeoutExpired):
    if attempt==2: raise
    subprocess.run(['adb','wait-for-device'],check=True,timeout=25)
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
 with open('screens/failure-ui.xml','wb') as f:f.write(adb('exec-out','cat','/sdcard/s.xml'))
 raise AssertionError(text)
def assert_customer_booking_summary():
 adb('shell','uiautomator','dump','/sdcard/s.xml')
 nodes=ET.fromstring(adb('exec-out','cat','/sdcard/s.xml')).iter('node')
 visible=' '.join(n.get('text','')+' '+n.get('content-desc','') for n in nodes).casefold()
 for hidden in ('view service location','sampletown','booked by:','preference: avoid calling before arrival','customer name and address available after acceptance'):
  assert hidden not in visible, 'Unexpected customer booking detail: '+hidden

def click(text, scroll=False):
 x,y,u,v=find(text,scroll)
 adb('shell','input','tap',str((x+u)//2),str((y+v)//2))
def screenshot(name):
 with open('screens/'+name+'.png','wb') as f:f.write(adb('exec-out','screencap','-p'))
find('Categories')
find('Add service address')
click('Add service address')
find('Manage addresses')
find('House and street')
click('Cancel')
screenshot('home')
click('Appliances')
click('AC service & repair')
find('Choose a service')
screenshot('ac-care')
click('AC cleaning')
find('How many ACs need cleaning?')
click('2 ACs')
find('₹1150')
find('You save ₹100')
screenshot('ac-options')
click('Add to cart')
find('AC cleaning · 2 units in cart')
click('View cart')
find('Payment summary')
find('₹1150')
# Change the existing package, rather than adding another cleaning package.
click('Edit package')
click('3 ACs')
click('Update cart')
find('₹1575')
click('Edit package')
click('2 ACs')
click('Update cart')
find('₹1150')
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
def fill_address_field(label,value):
 for _ in range(7):
  adb("shell","uiautomator","dump","/sdcard/address-fields.xml")
  nodes=ET.fromstring(adb("exec-out","cat","/sdcard/address-fields.xml")).iter("node")
  matched=next((n for n in nodes if n.get("class")=="android.widget.EditText" and label in (n.get("content-desc"),n.get("text"),n.get("hint"))),None)
  if matched is not None:
   x,y,u,v=map(int,re.findall(r'\d+',matched.get("bounds")))
   if u>x and v>y:
    adb("shell","input","tap",str((x+u)//2),str((y+v)//2))
    adb("shell","input","text",value)
    time.sleep(0.4)
    if re.search(rb"(?:mInputShown|mIsInputViewShown)=true\b",adb("shell","dumpsys","input_method")):
     adb("shell","input","keyevent","4")
    return
  adb("shell","input","swipe","540","1350","540","650","450")
 screenshot("failure-address")
 raise AssertionError("Address input not found: "+label)
fill_address_field("House and street","12%sSample%sStreet")
fill_address_field("Town or city","SampleTown")
fill_address_field("6-digit PIN code","515001")
find("Demo customer",scroll=True)
click("Continue to schedule",scroll=True)
find("Step 2 of 4")
screenshot("schedule")
click("Continue to payment")
find("Step 3 of 4")
find("UPI apps · simulation")
find("Google Pay · test",scroll=True)
find("PhonePe · test",scroll=True)
find("CRED UPI · test",scroll=True)
find("Samsung Pay UPI · test",scroll=True)
find("Debit card",scroll=True)
find("Wallet · test",scroll=True)
find("Amazon Pay wallet · test",scroll=True)
find("MobiKwik wallet · test",scroll=True)
find("Net banking · test",scroll=True)
find("LazyPay · test",scroll=True)
click("Decline payment",scroll=True)
for attempt in range(3):
 adb('shell','uiautomator','dump','/sdcard/s.xml')
 tree=ET.fromstring(adb('exec-out','cat','/sdcard/s.xml'))
 if any(e.get('text')=='Decline payment · test' and e.get('checked')=='true' for e in tree.iter('node')): break
 click("Decline payment",scroll=True)
else: raise AssertionError("Decline test payment was not selected")
click("Review booking")
find("Step 4 of 4")
screenshot("review")
click("Edit address",scroll=True)
find("SampleTown")
click("Save address",scroll=True)
find("Step 4 of 4")
click("Confirm test booking")
find("Booking not confirmed",scroll=True)
click("Edit payment",scroll=True)
click("UPI · test",scroll=True)
click("Save payment")
find("Step 4 of 4")
click("Confirm test booking")
find("Test booking confirmed")
find("Awaiting partner")
screenshot("confirmed")
click("View bookings")
find("Awaiting partner")
assert_customer_booking_summary()
click("Active (1)")
find("Awaiting partner")
click("All (1)")
adb('shell','am','start','-W','-n',f'{package_prefix}.partner/rc.Main')
find('Customer name and address available after acceptance',scroll=True)
find('simulated success (no money)',scroll=True)
screenshot('partner')
click('Accept job',scroll=True)
exact_button('Confirm')
find('Booked by: Demo customer',scroll=True)
find('SampleTown',scroll=True)
find('Navigate with Google Maps',scroll=True)
screenshot('partner-accepted')
for step in ['Start work','Complete']:
 click(step,scroll=True)
 exact_button('Confirm')
find('Completed')
adb('shell','am','start','-W','-n',f'{package_prefix}.app/rc.Main')
click('Bookings')
find('Completed')
assert_customer_booking_summary()
click('Past (1)')
find('Completed')
click('All (1)')
screenshot('complete')
print('PASS AC landing, package selector, cart package replacement, saved cart and coupon, four-step checkout and partner navigation, address edit, payment retry, partner lifecycle')

# Discover new purifier variants through the customer category and cart UI.
adb('shell','am','force-stop',f'{package_prefix}.app')
adb('shell','am','start','-W','-n',f'{package_prefix}.app/rc.Main')
find('Categories')
click('Appliances')
click('Try tap, wiring or tractor')
adb('shell','input','text','Air%spurifier')
if b'mInputShown=true' in adb('shell','dumpsys','input_method'):
 adb('shell','input','keyevent','4')
click('Air purifier filter cleaning',scroll=True)
find('Air purifier internal cleaning',scroll=True)
click('Air purifier internal cleaning',scroll=True)
click('Add to cart',scroll=True)
click('View cart')
find('Air purifier internal cleaning',scroll=True)
find('₹749')
screenshot('purifier-cart')
print('PASS air purifier search, service variant and cart')

# Return to a known customer home screen, rather than matching a possible
# booking-address label containing "Home" after switching apps.
adb('shell','am','force-stop',f'{package_prefix}.app')
adb('shell','am','start','-W','-n',f'{package_prefix}.app/rc.Main')
find('Categories')
click('Repairs',scroll=True)
find('Home repairs')
click('Electrician')
find('Find your job')
click('Plug replacement',scroll=True)
find('Regular plug replacement')
find('Power plug replacement')
click('Add regular plug replacement')
find('Done · 1 selected · ₹89')
click('Done')
click('View cart')
find('Electrician')
find('₹89')
screenshot('electrician-cart')
print('PASS electrician repair menu, grouped service, variant picker, quantity and grouped cart')

# Check both new trade menus and the actual cart variants.
for trade,task,option,amount in [('Plumber','Tap repair','standard tap fault repair',129),('Carpenter','Door service','basic wooden door adjustment',99)]:
 adb('shell','am','force-stop',f'{package_prefix}.app')
 adb('shell','am','start','-W','-n',f'{package_prefix}.app/rc.Main')
 find('Categories')
 click('Repairs',scroll=True)
 find('Home repairs')
 click(trade)
 find('Find your job')
 click(task,scroll=True)
 find('₹'+str(amount))
 click('Add '+option,scroll=True)
 find('Done · 1 selected · ₹'+str(amount))
 click('Done')
 click('View cart')
 find(option,scroll=True)
 screenshot(trade.lower()+'-cart')
print('PASS plumbing and carpentry grouped service variants and cart selection')


# Exercise the live updater on a new foreground customer session.
adb("shell","am","force-stop",f"{package_prefix}.app")
adb("shell","am","start","-W","-n",f"{package_prefix}.app/rc.Main")
# Target the clickable profile icon, not the nonclickable footer text. A
# background refresh on slower emulators may briefly rebuild the Home view.
for attempt in range(8):
 time.sleep(1)
 adb("shell","uiautomator","dump","/sdcard/s.xml")
 tree=ET.fromstring(adb("exec-out","cat","/sdcard/s.xml"))
 nodes=list(tree.iter("node"))
 if any(n.get("text")=="My account" for n in nodes):
  break
 account=next((n for n in nodes if n.get("content-desc")=="Account" and n.get("clickable")=="true"),None)
 if account is not None:
  x,y,u,v=map(int,re.findall(r'\d+',account.get("bounds")))
  if u>x and v>y:
   adb("shell","input","tap",str((x+u)//2),str((y+v)//2))
else:
 screenshot("failure")
 raise AssertionError("Profile icon did not open account")
# Test actual keyboard visibility. The emulator may expose a hardware keyboard.
adb("shell","settings","put","secure","show_ime_with_hard_keyboard","1")
def tap_edit(label):
 for _ in range(5):
  adb("shell","uiautomator","dump","/sdcard/fields.xml")
  nodes=ET.fromstring(adb("exec-out","cat","/sdcard/fields.xml")).iter("node")
  for n in nodes:
   if n.get("class")=="android.widget.EditText" and label in (n.get("content-desc"),n.get("text"),n.get("hint")):
    x,y,u,v=map(int,re.findall(r"\d+",n.get("bounds")))
    if u>x and v>y:
     adb("shell","input","tap",str((x+u)//2),str((y+v)//2))
     return
  time.sleep(1)
 screenshot("failure")
 raise AssertionError("Editable field is not visible: "+label)
def require_keyboard():
 for _ in range(12):
  state=adb("shell","dumpsys","input_method").decode(errors="replace")
  if re.search(r"(?:mInputShown|mIsInputViewShown)=true\b",state):
   return
  time.sleep(1)
 screenshot("keyboard-failure")
 raise AssertionError("On-screen keyboard did not open")
def hide_keyboard():
 adb("shell","input","keyevent","4")
 time.sleep(1)
click("Sign in / Register / Profile")
find("Welcome back")
tap_edit("Email address")
require_keyboard()
adb("shell","input","text","sample")
find("sample")
screenshot("account-login-keyboard")
hide_keyboard()
find("Welcome back")
screenshot("account-login")
click("New customer? Register",scroll=True)
find("Create your account")
tap_edit("Full name")
require_keyboard()
adb("shell","input","text","Sample")
find("Sample")
screenshot("account-register-keyboard")
hide_keyboard()
tap_edit("Mobile number")
require_keyboard()
adb("shell","input","text","9876543210")
find("9876543210")
screenshot("account-phone-keyboard")
hide_keyboard()
find("Create your account")
screenshot("account-register")
# No live credentials, registration, SMS or personal data used by CI.
adb("shell","input","keyevent","4")
find("My account")
print("PASS login and registration screens")
# Account settings must update the real local checkout preferences.
click("Manage addresses",scroll=True)
fill_address_field("House and street","SampleAddress")
fill_address_field("Town or city","SampleTown")
fill_address_field("6-digit PIN code","515001")
exact_button("Save address")
find("SampleAddress",scroll=True)
click("Manage payment methods",scroll=True)
click("PhonePe · test",scroll=True)
exact_button("Save preference")
find("PhonePe · test",scroll=True)
screenshot("account-settings")
print("PASS account address and payment preferences")
find("Check for updates",scroll=True)
click("Check for updates",scroll=True)
if ".test." in package_prefix:
 find("This preview does not use the permanent update channel")
else:
 find("You're up to date")
exact_button("OK")
screenshot("update-checked")
print("PASS update menu and release channel check")
