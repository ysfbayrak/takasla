import React, { useState, useEffect } from "react";
import { MessageCircle, ArrowRightLeft } from "lucide-react";
import { labels, fields, price } from "./ui";

function Thread({ o, me, run, request }) {
  const [messages, set] = useState([]);
  const url = "/offers/" + o.offer_id + "/messages";
  useEffect(() => {
    let live = true;
    const refresh = () =>
      request(url)
        .then((data) => {
          if (live) set(data);
        })
        .catch(() => {});
    refresh();
    const timer = setInterval(refresh, 7000);
    return () => {
      live = false;
      clearInterval(timer);
    };
  }, [url]);
  return (
    <section className="thread">
      <h3>Özel mesajlar</h3>
      {!messages.length && <small>Henüz mesaj yok.</small>}
      {messages.map((m, i) => (
        <p key={i} className={m.sender_user_id === me ? "sent" : ""}>
          {m.content}
        </p>
      ))}
      <form
        className="row"
        onSubmit={(e) => {
          e.preventDefault();
          const form = e.currentTarget,
            data = fields(e);
          run(async () => {
            await request(url, data);
            form.reset();
            set(await request(url));
          });
        }}
      >
        <input required name="content" maxLength="2000" aria-label="Mesaj" placeholder="Mesaj yaz…" />
        <button>Gönder</button>
      </form>
    </section>
  );
}

export default function Trade({ o, user, open, mutate, profile, run, request }) {
  const [chat, toggle] = useState(false);
  const sender = o.sender_user_id === user.user_id;
  const mine = sender ? "sender" : "receiver",
    other = sender ? "receiver" : "sender";
  const items = JSON.parse(o.items);
  const state = o.deal_status;
  const url = "/deals/" + o.deal_id + "/";
  const respond = (action) => mutate("/offers/" + o.offer_id + "/" + action + "?version=" + o.version, {});
  const own = o[mine + "_tracking_code"],
    theirs = o[other + "_tracking_code"];
  const amount = o.cash_difference * (sender ? 1 : -1);
  return (
    <article className="trade" id={"offer" + o.offer_id}>
      <div className="row">
        <button className="link" onClick={() => profile(o[other + "_user_id"])}>
          {o[other]} · #{o.offer_id}
        </button>
        <span className="badge">{labels[state || o.status]}</span>
      </div>
      <div className="exchange">
        {(sender ? ["Offered", "Requested"] : ["Requested", "Offered"]).map((role, i) => (
          <React.Fragment key={role}>
            {!!i && <ArrowRightLeft />}
            <div>
              <small>{i ? "Aldıklarım" : "Verdiklerim"}</small>
              <h3>
                {items
                  .filter((x) => x.role === role)
                  .map((x) => x.title)
                  .join(", ")}
              </h3>
            </div>
          </React.Fragment>
        ))}
      </div>
      <p>
        {amount === 0
          ? "Sadece ürün takası"
          : (amount > 0 ? "Ödeyeceğin fark · " : "Alacağın fark · ") + price(Math.abs(amount))}
      </p>
      <div className="actions">
        <button className="soft" onClick={() => toggle(!chat)}>
          <MessageCircle size={17} /> Mesajlar
        </button>
        {o.status === "Pending" &&
          (sender ? (
            <>
              <button onClick={() => open({ type: "editOffer", offer: o })}>Düzenle</button>
              <button className="danger" onClick={() => respond("cancel")}>
                Teklifi iptal et
              </button>
            </>
          ) : (
            <>
              <button onClick={() => respond("accept")}>Kabul et</button>
              <button className="danger" onClick={() => respond("reject")}>
                Reddet
              </button>
            </>
          ))}
      </div>
      {chat && <Thread {...{ o, me: user.user_id, run, request }} />}
      {state && state !== "Cancelled" && (
        <section className="shipment">
          <p>
            Gönderim kodun · {own || "Bekleniyor"}
            <br />
            Gelen kargo · {theirs || "Bekleniyor"}
          </p>
          {state === "ShipmentPending" && !own && (
            <form
              className="row"
              onSubmit={(e) => {
                e.preventDefault();
                mutate(url + "ship", fields(e));
              }}
            >
              <input
                name="value"
                required
                maxLength="100"
                aria-label="Takip kodu"
                placeholder="Takip kodu"
              />
              <button>Kodu kaydet</button>
            </form>
          )}
          <div className="actions">
            {state === "ShipmentPending" && !own && !theirs && (
              <button className="danger" onClick={() => mutate(url + "cancel", {})}>
                Takası iptal et
              </button>
            )}
            {state === "InTransit" &&
              (o[mine + "_received_at"] ? (
                <small>Karşı tarafın onayı bekleniyor.</small>
              ) : (
                <button onClick={() => mutate(url + "receive", {})}>Teslim aldım</button>
              ))}
            {(own || theirs) && ["ShipmentPending", "InTransit"].includes(state) && (
              <button className="danger" onClick={() => open({ type: "dispute", url: url + "dispute" })}>
                Uyuşmazlık aç
              </button>
            )}
            {state !== "Disputed" && (
              <button className="link" onClick={() => open({ type: "report", deal: o.deal_id })}>
                Takası bildir
              </button>
            )}
          </div>
          {state === "Disputed" && <p>Yönetici incelemesi sürüyor. İlanlar kilitli.</p>}
          {state === "Completed" &&
            (o.rating ? (
              <p>Verdiğin puan · {o.rating}/5</p>
            ) : (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  mutate(url + "review", fields(e));
                }}
              >
                <label>
                  Partnerini değerlendir
                  <select name="rating">
                    {[5, 4, 3, 2, 1].map((n) => (
                      <option value={n} key={n}>
                        {n} yıldız
                      </option>
                    ))}
                  </select>
                </label>
                <textarea name="comment" aria-label="Yorum" placeholder="Yorumun" maxLength="2000" />
                <button>Değerlendir</button>
              </form>
            ))}
        </section>
      )}
    </article>
  );
}

export function Admin({ user, mutate }) {
  const act = (id, a) => mutate("/admin/" + id + "/" + a, {});
  return (
    <div className="panels">
      <section>
        <h2>Açık şikâyetler ({user.reports.length})</h2>
        {user.reports.map((r) => (
          <article key={r.report_id}>
            <b>
              {r.username} · {r.title ? r.title + " (üye #" + r.owner + ")" : "Takas #" + r.deal_id}
            </b>
            <p>{r.reason}</p>
            <div className="actions">
              {r.removable && (
                <button
                  className="danger"
                  onClick={() => {
                    if (window.confirm("İlan kaldırılsın ve gönderilmemiş takas iptal edilsin mi?"))
                      act(r.report_id, "removeBeforeShipment");
                  }}
                >
                  Takası iptal et ve ilanı kaldır
                </button>
              )}
              {r.listing_status === "Active" && (
                <button className="danger" onClick={() => act(r.listing_id, "remove")}>
                  İlanı kaldır
                </button>
              )}
              <button onClick={() => act(r.report_id, "resolve")}>Çözüldü</button>
              <button className="soft" onClick={() => act(r.report_id, "dismiss")}>
                Reddet
              </button>
            </div>
          </article>
        ))}
        <h2>Uyuşmazlıklar ({user.disputes.length})</h2>
        {user.disputes.map((d) => (
          <article key={d.deal_id}>
            <b>
              Takas #{d.deal_id} · Üyeler #{d.sender_user_id} ve #{d.receiver_user_id}
            </b>
            <p>
              Kodlar · {d.sender_tracking_code || "—"} / {d.receiver_tracking_code || "—"}
            </p>
            <button onClick={() => act(d.deal_id, "resume")}>Çözümü onayla ve sürdür</button>
          </article>
        ))}
      </section>
      <section>
        <h2>Üyeler</h2>
        {user.users.map((u) => (
          <article className="row" key={u.user_id}>
            <b>
              #{u.user_id} {u.username}
            </b>
            <button className="soft" onClick={() => act(u.user_id, u.is_suspended ? "restore" : "suspend")}>
              {u.is_suspended ? "Etkinleştir" : "Askıya al"}
            </button>
          </article>
        ))}
      </section>
    </div>
  );
}
