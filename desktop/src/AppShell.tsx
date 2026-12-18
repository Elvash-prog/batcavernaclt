
const nav=[
 ['home','⌂','Início'],['library','▦','Biblioteca'],['discover','◈','Minha Steam'],
 ['social','◉','Social'],['chat','✦','Chat'],['friends','♙','Amigos'],
 ['notifications','●','Notificações'],['profile','◎','Meu perfil'],['settings','⚙','Configurações']
] as const;

function Login(){return <section id="loginScreen" className="login-screen login5">
 <div className="login5-hero"><span className="login5-badge">BATCAVERNA DOS CLTs</span><h1>Sua coleção inteira,<br/>numa caverna só.</h1><p>Jogos, filmes, séries e animes, com conquistas da Steam e do RetroAchievements e os amigos ao lado.</p><small className="login5-note">A caverna muda com o seu tema.</small></div>
 <div className="auth-panel">
  <div className="brand-mark login5-brand"><img src="icon.png" alt=""/><span>BatCaverna</span></div>
  <form id="loginForm" className="login-panel"><div><h2>Bem-vindo de volta</h2><p className="panel-note">Entre para ver sua biblioteca, conquistas e amigos.</p></div><label>E-mail ou usuário<input name="identifier" autoComplete="username" required/></label><label>Senha<input name="password" type="password" autoComplete="current-password" required/></label><div className="auth-row"><label className="remember"><input name="remember" type="checkbox"/> Manter conectado</label><button type="button" className="link-button" data-auth="recover">Esqueci a senha</button></div><button className="primary" type="submit" data-idle-label="Entrar">Entrar</button><p id="loginError" className="error" role="alert"/><div className="auth-switch">Primeira vez aqui? <button type="button" className="link-button" data-auth="register">Criar meu perfil</button></div></form>
  <form id="registerForm" className="login-panel" hidden><div><h2>Criar perfil</h2><p className="panel-note">Comece sua BatCaverna em poucos passos.</p></div><label>Nome público<input name="name" maxLength={40} required/></label><label>Nome de usuário<input name="username" maxLength={40} pattern="[A-Za-z0-9_.-]+" required/></label><label>E-mail<input name="email" type="email" autoComplete="email" required/></label><label>Senha<input name="password" type="password" minLength={12} autoComplete="new-password" required/></label><button className="primary" type="submit">Criar meu perfil</button><p className="error" role="alert"/><div className="auth-switch"><button type="button" className="link-button" data-email-proof="signup">Já recebi a confirmação</button> Já tem conta? <button type="button" className="link-button" data-auth="login">Entrar</button></div></form>
  <form id="recoverForm" className="login-panel" hidden><div><h2>Recuperar senha</h2><p className="panel-note">Receba o e-mail e conclua a recuperação aqui no aplicativo.</p></div><label>E-mail<input name="email" type="email" autoComplete="email" required/></label><button className="primary" type="submit">Enviar e-mail</button><p className="error" role="alert"/><div className="auth-switch"><button type="button" className="link-button" data-email-proof="recovery">Já recebi o e-mail</button><button type="button" className="link-button" data-auth="login">Voltar para entrar</button></div></form>
 </div>
 </section>}

export default function AppShell(){

 return <><Login/><div id="appShell" className="app-shell" hidden><aside className="sidebar"><div className="logo"><img src="icon.png" alt=""/><strong>BatCaverna</strong></div><nav id="mainNav">{nav.map(([view,icon,label])=><button key={view} data-view={view} className={view==='home'?'active':''}><span>{icon}</span>{label}{view==='notifications'&&<b id="navUnread" hidden/>}</button>)}</nav><div className="sidebar-foot"><small>Windows <span id="appVersion"/></small></div></aside><main><header className="topbar"><div><span id="pageEyebrow" className="eyebrow">VISÃO GERAL</span><h1 id="pageTitle">Início</h1></div><div className="account"><img id="accountAvatar" alt=""/><div><strong id="accountName">Minha conta</strong><small id="accountStatus">Online</small></div></div></header><div id="content" className="content" aria-live="polite"/></main></div><div id="toast" className="toast" role="status" hidden/></>;
}
