"""Run against an isolated, freshly migrated database and a matching local application."""
import concurrent.futures
import json
import os
import secrets
import subprocess
import threading
import urllib.request
import urllib.error

BASE = os.environ['TEST_URL'] + '/api/'
DB = os.environ['TEST_DB']
assert DB.endswith('_test')


def sql(statement):
    return subprocess.check_output(['psql', '-XAtq', '-v', 'ON_ERROR_STOP=1', '-d', DB, '-c', statement], text=True).strip()


def api(token, path, body=None, expected=(200,), method=None):
    req = urllib.request.Request(BASE + path, None if body is None else json.dumps(body).encode(),
                                 {'Content-Type': 'application/json'}, method=method)
    if token:
        req.add_header('Authorization', 'Bearer ' + token)
    try:
        response = urllib.request.urlopen(req, timeout=20)
    except urllib.error.HTTPError as e:
        response = e
    data = response.read()
    assert response.status in expected, (path, response.status, data[:250])
    if response.status == 200:
        return json.loads(data)


prefix = secrets.token_hex(5)
password = secrets.token_hex(12)


def member(name):
    params = dict(username=name + prefix, email=name + prefix + '@example.org', password=password)
    api(None, 'register', params)
    params.pop('username')
    token = api(None, 'login', params)['token']
    return token, api(token, 'me')['user_id']


a, alice = member('alice')
b, bob = member('bob')
c, clara = member('clara')
admin, manager = member('manager')
assert sql(f"select count(*) from users where user_id={manager}") == '1'
sql(f"update users set role='Admin' where user_id={manager}")
api(None, 'me', expected=(401,))
api('invalid', 'me', expected=(401,))
api(a, f'admin/{bob}/suspend', {}, (403,))


def item(token, title):
    return api(token, 'listings', dict(title=title, description='demo', category='Photo', condition='Used', images=[]))


x, y, z = item(a, 'Camera'), item(b, 'Lens'), item(c, 'Tripod')
api(b, f'favorites/{x}', {}, method='PUT')
assert any(row['listing_id'] == x for row in api(b,'me')['favorites'])
assert any(row['listing_id'] == x for row in api(None,'catalog?q=cam&condition=Used&category=Photo'))


def proposal(source, target):
    return dict(receiver=bob, offered=[source], requested=[target], cash='-12.50')


def offer(token, oid):
    return next(o for o in api(token, 'me')['offers'] if o['offer_id'] == oid)


def accept(oid):
    return f"offers/{oid}/accept?version={offer(b, oid)['version']}"


api(a, 'offers', proposal(z,y), (403,))
o1 = api(a, 'offers', proposal(x,y))
o2 = api(c, 'offers', proposal(z,y))
api(c, f'offers/{o1}/messages', dict(content='unauthorized'), (403,))
api(a, f'offers/{o1}/messages', dict(content='Hello'))
assert api(b, f'offers/{o1}/messages')[0]['content']=='Hello'
stale = accept(o1)
api(a, f'offers/{o1}', dict(proposal(x,y), version=offer(a,o1)['version'],cash='3.25'))
api(b, stale, {}, (409,))
# Failure at the final notification must undo earlier status, deal and listing writes.
sql(f"""CREATE FUNCTION fail_{prefix}() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'injected'; END $$;
CREATE TRIGGER fail_{prefix} BEFORE INSERT ON notifications FOR EACH ROW
WHEN (NEW.offer_id={o1}) EXECUTE FUNCTION fail_{prefix}();""")
try:
    api(b, accept(o1), {}, (500,))
finally:
    sql(f"DROP TRIGGER fail_{prefix} ON notifications; DROP FUNCTION fail_{prefix}()")
assert sql(f"select count(*) from deals where offer_id={o1}")=='0'
assert sql(f"select count(*) from offers where offer_id in ({o1},{o2}) and status='Pending'")=='2'
assert sql(f"select count(*) from listings where listing_id in ({x},{y},{z}) and status='Active'")=='3'
assert int(sql("select count(*) from sql_query_log where sql_text like 'INSERT INTO deals%'"))>=1
for statement in ('CALL public.cancel_conflicting_offers(?)', 'CALL public.notify_offer_parties(?, ?)'):
    assert int(sql(f"select count(*) from sql_query_log where sql_text='{statement}'")) >= 1

barrier = threading.Barrier(2)


def race(path):
    barrier.wait(timeout=10)
    return api(b,path,{},(200,409))


with concurrent.futures.ThreadPoolExecutor(2) as pool:
    results=list(pool.map(race,[accept(o1),accept(o2)]))
assert results.count(None)==1
assert sql(f"select count(*) from deals where offer_id in ({o1},{o2})")=='1'
assert sql(f"select count(*) from offers where offer_id in ({o1},{o2}) and status='Cancelled'")=='1'
winner, owner, listing = (o1,a,x) if results[0] else (o2,c,z)
assert sql(f"select count(*) from listings where listing_id in ({listing},{y}) and status='Locked'")=='2'
deal=offer(b,winner)['deal_id']
api(owner, f'offers/{winner}',dict(proposal(listing,y),version=offer(b,winner)['version']),(409,))
api(owner, f'listings/{listing}',expected=(409,),method='DELETE')
api(owner, f'deals/{deal}/review',dict(rating=5),(409,))
api(owner, f'deals/{deal}/ship',dict(value='111'))
api(b, f'deals/{deal}/cancel',{},(409,))
api(b, f'deals/{deal}/dispute',dict(value='missing'))
assert offer(b,winner)['deal_status']=='Disputed'
api(b,f'deals/{deal}/ship',dict(value='222'),(409,))
api(admin,f'admin/{deal}/resume',{})
api(b,f'deals/{deal}/ship',dict(value='222'))
api(b,f'deals/{deal}/receive',{})
api(b,f'deals/{deal}/receive',{},(409,))
api(owner,f'deals/{deal}/receive',{})
assert offer(b,winner)['deal_status']=='Completed'
api(owner,f'deals/{deal}/review',dict(rating=5,comment='Great'))
api(owner,f'deals/{deal}/review',dict(rating=2),(409,))
assert api(owner,f'users/{bob}')['rating_score']==5
assert sql(f"select count(*) from listings where listing_id in ({listing},{y}) and status='Traded'")=='2'
api(admin,f'admin/{bob}/suspend',{})
api(b,'me',expected=(401,))
api(admin,f'admin/{bob}/restore',{})
assert api(b,'me')['notifications']
assert sql(f"select count(*) from sql_query_log where sql_text like '%{password}%' or sql_text like '%{prefix}%'")=='0'
print('PASS: Phase 2 scenarios, concurrency, rollback, moderation, exchange, access and audit')

# Multi-item offer and pre-shipment cancellation restore all listings.
items = [item(a,'Frame'),item(a,'Stand'),item(b,'Phone'),item(b,'Tablet')]
bundle = dict(receiver=bob,offered=items[:2],requested=items[2:],cash='0.00')
oid = api(a,'offers',bundle)
api(b,accept(oid),{})
d=offer(b,oid)['deal_id']
api(c,f'deals/{d}/ship',dict(value='x'),(403,))
api(b,f'deals/{d}/cancel',{})
assert {i['listing_id'] for i in api(None,'catalog')} >= set(items)
for who,action,state in [(a,'cancel','Cancelled'),(b,'reject','Rejected')]:
    oid=api(a,'offers',bundle)
    api(who,f"offers/{oid}/{action}?version={offer(who,oid)['version']}",{})
    assert offer(a,oid)['status']==state
oid=api(a,'offers',bundle)
api(a,'reports',dict(listing=items[2],reason='inspect'))
report=next(r for r in api(admin,'me')['reports'] if r['listing_id']==items[2])
api(admin,f'admin/{items[2]}/remove',{})
api(admin,f"admin/{report['report_id']}/resolve",{})
assert offer(a,oid)['status']=='Cancelled'
api(a,'read',{})
assert all(n['read_at'] for n in api(a,'me')['notifications'])
row=next(l for l in api(a,'me')['mine'] if l['listing_id']==items[0])
edit=dict(title='New title',description='Good',category='Photo',condition='Used',version=row['version'],
          images=['https://example.invalid/'+str(i) for i in range(5)])
api(a,f'listings/{items[0]}',edit)
api(a,f'listings/{items[0]}',edit,(409,))
api(a,'listings',dict(edit,images=edit['images']+['https://example.invalid/6']),(400,))
api(a,'listings',dict(edit,images=['javascript:bad']),(400,))
print('PASS: bundles, edit conflicts, reports, cancellation, rejection and media validation')
source,target=item(a,'Chair'),item(b,'Table')
oid=api(a,'offers',proposal(source,target))
api(c,'reports',dict(listing=target,reason='check'))
api(b,accept(oid),{})
report=next(r for r in api(admin,'me')['reports'] if r['listing_id']==target)
assert report['removable']
api(admin,f"admin/{report['report_id']}/removeBeforeShipment",{})
assert offer(a,oid)['deal_status']=='Cancelled'
assert sql(f'select status from listings where listing_id={source}')=='Active'
assert sql(f'select status from listings where listing_id={target}')=='Removed'
print('PASS: manual pre-shipment resolution')

# Guard the public JSON contract when switching JDBC results to typed records.
profile = api(b, f'users/{alice}')
assert set(profile) == {'username', 'user_id', 'rating_score', 'review_count', 'reviews'}
personal = api(a, 'me')
assert set(personal) == set(profile) | {
    'role', 'email', 'is_suspended', 'mine', 'favorites', 'notifications', 'offers'
}
assert personal['is_suspended'] is False
assert set(api(admin, 'me')) == set(personal) | {'users', 'reports', 'disputes'}
assert set(personal['mine'][0]) == {
    'listing_id', 'user_id', 'title', 'description', 'category', 'condition',
    'status', 'created_at', 'version', 'username', 'rating_score', 'images'
}
assert set(personal['offers'][0]) == {
    'offer_id', 'sender_user_id', 'receiver_user_id', 'cash_difference', 'status',
    'created_at', 'version', 'sender', 'receiver', 'deal_id', 'deal_status', 'items',
    'sender_tracking_code', 'receiver_tracking_code', 'sender_received_at', 'receiver_received_at', 'rating'
}
assert isinstance(json.loads(personal['offers'][0]['items']), list)
assert set(personal['notifications'][0]) == {
    'notification_id', 'user_id', 'offer_id', 'content', 'created_at', 'read_at'
}
print('PASS: profile, dashboard, role visibility and JSON field names')

# Historical system labels must render in English without rewriting user content.
old_id = item(a, 'Vintage')
sql(f"update listings set category='Kitap', condition='Yeni gibi' where listing_id={old_id}")
old_listing = next(row for row in api(None, 'catalog?category=Books&condition=Like%20new')
                   if row['listing_id'] == old_id)
assert (old_listing['category'], old_listing['condition']) == ('Books', 'Like new')
sql(f"insert into notifications(user_id,offer_id,content) values ({alice},{oid},'Yeni mesaj')")
alerts = api(a,'me')['notifications']
assert alerts[0]['content'] == 'New message'
assert any(n['content'] == 'Offer accepted. Enter your tracking number.' for n in alerts)
print('PASS: English labels, filters and notifications for existing and new records')
