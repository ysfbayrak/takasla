import React, { useState, useEffect, useRef } from "react";
import { createRoot } from "react-dom/client";
import {
  ArrowLeftRight,
  Plus,
  Heart,
  Bell,
  Search,
  Star,
  LogOut,
  PackageOpen,
  ArrowUpRight,
} from "lucide-react";
import { Dialog, Picture, Hero, ListingForm, Proposal, fields, labels, images } from "./ui";
import Trade, { Admin } from "./Trade";
import "./style.css";

const titles = {
  login: "Giriş yap",
  register: "Üye ol",
  new: "İlan ver",
  edit: "İlanı düzenle",
  detail: "İlan detayı",
  offer: "Takas teklif et",
  editOffer: "Teklifi düzenle",
  report: "Şikâyet bildir",
  dispute: "Uyuşmazlık aç",
  profile: "Profil",
  alerts: "Bildirimler",
  remove: "İlanı kaldır",
};
const tabs = ["Keşfet", "Favoriler", "İlanlarım", "Takaslarım", "Yönetim"];

function App() {
  const [user, setUser] = useState(null),
    [all, setAll] = useState([]),
    [tab, setTab] = useState(0);
  const [modal, open] = useState(null),
    [index, pick] = useState(0);
  const [q, search] = useState(""),
    [cat, category] = useState(""),
    [cond, condition] = useState("");
  const [error, fail] = useState(""),
    [success, done] = useState(""),
    [busy, wait] = useState(false),
    [loading, load] = useState(true);
  const epoch = useRef(0),
    lock = useRef(false);
  const me = user?.user_id,
    l = modal?.listing,
    type = modal?.type;
  const nav = (i) => {
    setTab(i);
    search("");
    category("");
    condition("");
    open(null);
    fail("");
    window.scrollTo(0, 0);
  };
  function logout() {
    sessionStorage.removeItem("token");
    epoch.current++;
    setUser(null);
    setAll([]);
    nav(0);
    refresh().catch((e) => fail(e.message));
  }
  async function request(path, data, method) {
    const token = sessionStorage.getItem("token");
    const res = await fetch("/api" + path, {
      method: method || (data ? "POST" : "GET"),
      headers: {
        "Content-Type": "application/json",
        ...(token ? { Authorization: "Bearer " + token } : {}),
      },
      body: JSON.stringify(data),
    });
    if (res.status === 401 && token) {
      if (token === sessionStorage.getItem("token")) logout();
      throw Error("Oturum sona erdi. Tekrar giriş yapın.");
    }
    const result = await res.json().catch(() => null);
    if (!res.ok) throw Error(result?.message || "İşlem tamamlanamadı. Bilgileri kontrol edin.");
    return result;
  }
  async function refresh() {
    const seq = ++epoch.current;
    const [items, account] = await Promise.all([
      request("/catalog"),
      sessionStorage.getItem("token") ? request("/me") : null,
    ]);
    if (seq === epoch.current) {
      setAll(items);
      setUser(account);
    }
  }
  useEffect(() => {
    refresh()
      .catch((e) => fail(e.message))
      .finally(() => load(false));
    const timer = setInterval(() => {
      if (!document.hidden && !lock.current) refresh().catch((e) => fail(e.message));
    }, 20000);
    return () => clearInterval(timer);
  }, []);
  useEffect(() => {
    if (success) {
      const t = setTimeout(() => done(""), 3000);
      return () => clearTimeout(t);
    }
  }, [success]);
  function show(m) {
    fail("");
    pick(0);
    open(m);
  }
  const auth = (action) => (me ? action() : show({ type: "login" }));
  async function run(action) {
    if (lock.current) return;
    lock.current = true;
    wait(true);
    fail("");
    done("");
    try {
      await action();
    } catch (e) {
      fail(e.message);
    } finally {
      wait(false);
      lock.current = false;
    }
  }
  function mutate(path, data, method, dest) {
    run(async () => {
      const result = await request(path, data, method);
      if (result?.token) sessionStorage.setItem("token", result.token);
      open(null);
      if (dest !== undefined) nav(dest);
      done("İşlem tamamlandı.");
      await refresh();
    });
  }
  const profile = (id) =>
    auth(() => run(async () => show({ type: "profile", person: await request("/users/" + id) })));
  const fav = (id) => user?.favorites.some((f) => f.listing_id === id);
  const source = tab === 2 ? user?.mine || [] : tab === 1 ? all.filter((i) => fav(i.listing_id)) : all;
  const filtered = source.filter(
    (i) =>
      (!cat || i.category === cat) &&
      (!cond || i.condition === cond) &&
      (i.title + " " + i.description).toLocaleLowerCase("tr").includes(q.trim().toLocaleLowerCase("tr")),
  );
  const alerts = user?.notifications.filter((n) => !n.read_at).length;
  const notice = (
    <>
      {error && (
        <div className="error" role="alert">
          {error}
        </div>
      )}
      {busy && <small role="status">İşleniyor…</small>}
    </>
  );
  return (
    <>
      <header>
        <div className="wrap bar">
          <button className="brand" onClick={() => nav(0)}>
            <ArrowLeftRight />
            takasla
          </button>
          <nav>
            {tabs.map((t, i) =>
              i === 4 && !user?.users ? null : (
                <button
                  className={tab === i ? "selected" : ""}
                  key={t}
                  onClick={() => (i ? auth(() => nav(i)) : nav(0))}
                >
                  {t}
                </button>
              ),
            )}
          </nav>
          <div className="actions">
            {user ? (
              <>
                <button aria-label="Bildirimler" className="icon" onClick={() => show({ type: "alerts" })}>
                  <Bell size={21} />
                  {!!alerts && <i>{alerts}</i>}
                </button>
                <button className="avatar" aria-label="Profil" onClick={() => profile(me)}>
                  {user.username[0].toLocaleUpperCase("tr")}
                </button>
              </>
            ) : (
              <button className="link" onClick={() => show({ type: "login" })}>
                Giriş yap
              </button>
            )}
            <button onClick={() => auth(() => show({ type: "new" }))}>
              <Plus size={18} />
              İlan ver
            </button>
          </div>
        </div>
      </header>
      <main className="wrap">
        {!modal && notice}
        {success && <aside role="status">{success}</aside>}
        {tab === 0 && <Hero />}
        <div className="row heading">
          <h2>
            {tab === 0 ? "Güncel ilanlar" : tabs[tab]} {tab < 3 && <small>{filtered.length}</small>}
          </h2>
          {tab === 3 && (
            <button className="soft" onClick={() => run(refresh)}>
              Yenile
            </button>
          )}
        </div>
        {tab < 3 && (
          <>
            <div className="filters">
              <label className="search">
                <Search size={20} />
                <input
                  type="search"
                  aria-label="İlan ara"
                  placeholder="Ne arıyorsun?"
                  value={q}
                  onChange={(e) => search(e.target.value)}
                />
              </label>
              {[
                ["category", "Tüm kategoriler", cat, category],
                ["condition", "Tüm durumlar", cond, condition],
              ].map(([key, text, value, set]) => (
                <select key={key} aria-label={text} value={value} onChange={(e) => set(e.target.value)}>
                  <option value="">{text}</option>
                  {[...new Set(source.map((l) => l[key]))].map((v) => (
                    <option key={v}>{v}</option>
                  ))}
                </select>
              ))}
            </div>
            <div className="grid">
              {filtered.map((item) => (
                <article key={item.listing_id} className="card">
                  <button className="product" onClick={() => show({ type: "detail", listing: item })}>
                    <Picture listing={item} />
                    <section>
                      <small>
                        {item.category} · {item.condition}
                      </small>
                      <h3>{item.title}</h3>
                      <div className="row">
                        <span>{tab === 2 ? labels[item.status] : item.username}</span>
                        <ArrowUpRight size={18} />
                      </div>
                    </section>
                  </button>
                  {tab !== 2 && (
                    <button
                      aria-label={fav(item.listing_id) ? "Favoriden çıkar" : "Favoriye ekle"}
                      className="heart"
                      onClick={() =>
                        auth(() =>
                          mutate(
                            "/favorites/" + item.listing_id,
                            {},
                            fav(item.listing_id) ? "DELETE" : "PUT",
                          ),
                        )
                      }
                    >
                      <Heart size={19} fill={fav(item.listing_id) ? "#ed795d" : "none"} />
                    </button>
                  )}
                </article>
              ))}
            </div>
          </>
        )}
        {tab === 3 && user && (
          <div className="panels">
            {user.offers.map((o) => (
              <Trade key={o.offer_id} {...{ o, user, open: show, mutate, profile, run, request }} />
            ))}
          </div>
        )}
        {tab === 4 && user?.users && <Admin {...{ user, mutate }} />}
        {(loading || (tab < 3 && !filtered.length) || (tab === 3 && !user?.offers.length)) && (
          <section className="empty">
            <PackageOpen size={42} />
            <h3>
              {loading
                ? "Yükleniyor…"
                : tab === 3
                  ? "Henüz teklif yok"
                  : tab === 1
                    ? "Favori ilan bulunamadı"
                    : "İlan bulunamadı"}
            </h3>
            {!loading && (
              <button
                className="soft"
                onClick={() => (tab === 0 ? auth(() => show({ type: "new" })) : nav(0))}
              >
                {tab === 0 ? "İlan oluştur" : "İlanları keşfet"}
              </button>
            )}
          </section>
        )}
      </main>
      {modal && (
        <Dialog title={titles[type]} close={() => show(null)}>
          {notice}
          {["login", "register"].includes(type) && (
            <form
              key={type}
              onSubmit={(e) => {
                e.preventDefault();
                mutate("/" + type, fields(e));
              }}
            >
              {type === "register" && (
                <label>
                  Kullanıcı adı
                  <input name="username" required maxLength="50" />
                </label>
              )}
              <label>
                E-posta
                <input name="email" required type="email" autoComplete="email" />
              </label>
              <label>
                Parola
                <input
                  name="password"
                  required
                  minLength="8"
                  maxLength="72"
                  type="password"
                  autoComplete={type === "login" ? "current-password" : "new-password"}
                />
              </label>
              <button>{titles[type]}</button>
              <button
                type="button"
                className="link"
                onClick={() => show({ type: type === "login" ? "register" : "login" })}
              >
                {type === "login" ? "Hesap oluştur" : "Giriş yap"}
              </button>
            </form>
          )}
          {["new", "edit"].includes(type) && (
            <ListingForm
              listing={l}
              save={(data) => mutate("/listings" + (l ? "/" + l.listing_id : ""), data, null, 2)}
            />
          )}
          {type === "detail" && (
            <>
              <Picture listing={l} index={index} />
              <div className="actions">
                {images(l).length > 1 &&
                  images(l).map((_, i) => (
                    <button key={i} className={i === index ? "" : "soft"} onClick={() => pick(i)}>
                      {i + 1}
                    </button>
                  ))}
              </div>
              <h2>{l.title}</h2>
              <small>
                {l.category} · {l.condition} · {labels[l.status]}
              </small>
              <p>{l.description}</p>
              <button className="link" onClick={() => profile(l.user_id)}>
                {l.username} <Star size={16} />
                {l.rating_score ?? "Henüz puan yok"}
              </button>
              {l.status === "Active" && (
                <div className="actions">
                  {l.user_id === me ? (
                    <>
                      <button onClick={() => show({ type: "edit", listing: l })}>Düzenle</button>
                      <button className="danger" onClick={() => show({ type: "remove", listing: l })}>
                        Kaldır
                      </button>
                    </>
                  ) : (
                    <>
                      <button
                        onClick={() =>
                          auth(() =>
                            show({
                              type: all.some((x) => x.user_id === me) ? "offer" : "new",
                              listing: all.some((x) => x.user_id === me) ? l : null,
                            }),
                          )
                        }
                      >
                        {me && !all.some((x) => x.user_id === me)
                          ? "Önce kendi ilanını oluştur"
                          : "Takas teklif et"}
                      </button>
                      <button
                        className="soft"
                        onClick={() => auth(() => show({ type: "report", listing: l }))}
                      >
                        İlanı bildir
                      </button>
                      {user?.users && (
                        <button className="danger" onClick={() => show({ type: "remove", listing: l })}>
                          Kaldır
                        </button>
                      )}
                    </>
                  )}
                </div>
              )}
            </>
          )}
          {type === "remove" && (
            <>
              <p>{l.title} kaldırılacak. İlgili bekleyen teklifler iptal edilecek.</p>
              <button
                className="danger"
                onClick={() =>
                  l.user_id === me
                    ? mutate("/listings/" + l.listing_id, {}, "DELETE")
                    : mutate("/admin/" + l.listing_id + "/remove", {})
                }
              >
                Kaldırmayı onayla
              </button>
            </>
          )}
          {["offer", "editOffer"].includes(type) && (
            <Proposal
              {...{ listing: l, offer: modal.offer, all, user }}
              save={(data) =>
                mutate("/offers" + (modal.offer ? "/" + modal.offer.offer_id : ""), data, null, 3)
              }
            />
          )}
          {["report", "dispute"].includes(type) && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                const reason = fields(e).reason;
                mutate(
                  modal.url || "/reports",
                  modal.url ? { value: reason } : { listing: l?.listing_id, deal: modal.deal, reason },
                );
              }}
            >
              <label>
                Sorunu açıkla
                <textarea name="reason" required maxLength="2000" />
              </label>
              <button>Yöneticiye gönder</button>
            </form>
          )}
          {type === "profile" && (
            <>
              <h3>{modal.person.username}</h3>
              <p>
                ★ {modal.person.rating_score ?? "—"} · {modal.person.review_count} değerlendirme
              </p>
              {modal.person.user_id === me && (
                <div className="actions">
                  <button onClick={() => nav(3)}>Takas geçmişim</button>
                  <button className="soft" onClick={logout}>
                    <LogOut size={16} /> Çıkış yap
                  </button>
                </div>
              )}
              {modal.person.reviews.map((r, i) => (
                <article key={i}>
                  <b>
                    {r.username} · {r.rating}/5
                  </b>
                  <p>{r.comment}</p>
                </article>
              ))}
            </>
          )}
          {type === "alerts" && (
            <>
              {alerts ? (
                <button onClick={() => mutate("/read", {})}>Tümünü okundu işaretle</button>
              ) : (
                <p>Yeni bildirimin yok.</p>
              )}
              {user.notifications.map((n) => (
                <button
                  className="note"
                  key={n.notification_id}
                  onClick={() => {
                    nav(3);
                    requestAnimationFrame(() =>
                      document.getElementById("offer" + n.offer_id)?.scrollIntoView(),
                    );
                  }}
                >
                  {!n.read_at ? "● " : ""}#{n.offer_id} · {n.content}
                </button>
              ))}
            </>
          )}
        </Dialog>
      )}
    </>
  );
}
createRoot(document.getElementById("root")).render(<App />);
