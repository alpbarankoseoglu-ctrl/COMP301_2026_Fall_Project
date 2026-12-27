"""Exercise queue recovery on the local Compose demo. Run from the repository root."""
import subprocess
import time
from workflow import account, call

def compose(action):
    subprocess.run(["docker","compose",action,"billing"],check=True)

def run():
    driver=account()
    busy=call("reservations/occupied")
    point=next(p for p in call("stations") if p["online"] and p["id"] not in busy)
    booking=call("reservations","POST",driver,{"pointId":point["id"]},201)
    session=call("sessions/"+booking["id"]+"/start","POST",driver,expected=201)
    compose("stop")
    try:
        call("sessions/"+session["id"]+"/stop","PUT",driver)
        for _ in range(40):
            time.sleep(1)
            row=call("sessions",token=driver)[0]
            if row["published"] and row["released"]:
                break
        else:
            raise AssertionError("No publisher confirmation or point release")
        print("PASS  Charging published and released while Billing was offline")
    finally:
        compose("start")
    for _ in range(120):
        try:
            rows=call("bills",token=driver)
            if rows:
                break
        except (AssertionError,OSError):
            pass
        time.sleep(1)
    else:
        raise AssertionError("Billing did not recover within two minutes")
    assert len(rows)==1 and rows[0]["sessionId"]==session["id"]
    print("PASS  Billing restart consumed the queued event and created exactly one bill")

if __name__=="__main__":
    run()
