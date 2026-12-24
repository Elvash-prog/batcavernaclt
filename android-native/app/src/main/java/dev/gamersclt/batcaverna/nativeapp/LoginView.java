package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

/** Entrada do app com as cores do ícone: entrar, criar perfil e confirmar o e-mail, tudo na mesma tela. */
public final class LoginView extends FrameLayout {
    private static final int TEXT=0xfff2f6f5,SOFT=0xffdce8e5,MUTED=0xffa9b9b5,FIELD=0xff1c2523,LINE=0xff2f3d3a,OUTLINE=0xff4a605b,ACCENT=0xff5fe3d3,ON_ACCENT=0xff06201c,LINK=0xff7eeadd;
    private static final int SIGN_IN=0,REGISTER=1,CODE=2;
    private final ScrollView scroll;
    private final LinearLayout form;
    private final LoginHero hero;
    private final TextView heading,subheading;
    private EditText username,password,name,email,confirmation,code;
    private TextView feedback,resend;
    private Button submit;
    private CheckBox remember;
    private int mode;
    private boolean busy;
    // Dados do cadastro que espera o código: ficam só na memória, para entrar direto depois de confirmar.
    private String pendingEmail="",pendingUser="",pendingPassword="";
    private boolean pendingRemember=true;
    private long resendAt;
    private final Runnable resendTick=this::updateResend;

    public LoginView(Context c){
        super(c);
        setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{LoginHero.TOP,LoginHero.TOP,LoginHero.BASE,LoginHero.BASE}));
        scroll=new ScrollView(c);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);addView(scroll,new LayoutParams(-1,-1));
        LinearLayout page=new LinearLayout(c);page.setOrientation(LinearLayout.VERTICAL);page.setGravity(Gravity.CENTER_HORIZONTAL);scroll.addView(page,new ScrollView.LayoutParams(-1,-1));
        int width=Math.min(getResources().getDisplayMetrics().widthPixels,dp(480));
        hero=new LoginHero(c);hero.setTag("login-hero");hero.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);page.addView(hero,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout titles=new LinearLayout(c);titles.setOrientation(LinearLayout.VERTICAL);titles.setPadding(dp(24),0,dp(24),dp(20));hero.addView(titles,new LinearLayout.LayoutParams(width,-2));
        heading=label("",32,TEXT,true);titles.addView(heading,params(-1,-2,0,0,0,6));
        subheading=label("",15,SOFT,false);titles.addView(subheading,params(-1,-2,0,0,0,0));
        form=new LinearLayout(c);form.setTag("login-form");form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(24),0,dp(24),dp(16));page.addView(form,new LinearLayout.LayoutParams(width,-2));
        TextView language=link(I18n.english(c)?"Português":"English");language.setTextColor(SOFT);I18n.skip(language);language.setTag("login-language");language.setPadding(dp(16),0,dp(16),0);
        language.setContentDescription(I18n.english(c)?"Mudar idioma para português":"Switch language to English");addView(language,new LayoutParams(-2,dp(48),Gravity.TOP|Gravity.END));
        language.setOnClickListener(v->{if(busy)return;I18n.set(getContext(),!I18n.english(getContext()));if(getContext() instanceof android.app.Activity)((android.app.Activity)getContext()).recreate();});
        showSignIn("");
    }

    /** Troca a etapa da tela. O mascote encolhe no cadastro, que tem mais campos. */
    private void step(int next,String title,String detail){
        mode=next;removeCallbacks(resendTick);form.removeAllViews();name=email=confirmation=code=null;remember=null;resend=null;
        heading.setText(title);subheading.setText(detail);hero.setMinimumHeight(dp(next==REGISTER?230:300));scroll.scrollTo(0,0);
    }
    private void showSignIn(String user){
        step(SIGN_IN,"Caverna dos CLTs","Jogos, filmes, séries e animes, com os amigos.");
        username=field("USUÁRIO","Usuário",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,24);username.setText(user);
        password=secret("SENHA","Senha");
        LinearLayout row=new LinearLayout(getContext());row.setGravity(Gravity.CENTER_VERTICAL);form.addView(row,params(-1,-2,0,0,0,8));
        remember=new CheckBox(getContext());remember.setText("Permanecer logado");remember.setTextColor(TEXT);remember.setTextSize(14);remember.setButtonTintList(ColorStateList.valueOf(ACCENT));remember.setChecked(true);remember.setMinHeight(dp(48));row.addView(remember,new LinearLayout.LayoutParams(0,-2,1));
        TextView recovery=link("Esqueci minha senha");recovery.setMinHeight(dp(48));recovery.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);row.addView(recovery,new LinearLayout.LayoutParams(-2,-2));recovery.setOnClickListener(v->{if(!busy)recovery();});
        submit=button("Entrar",true);submit.setOnClickListener(v->submit());
        Button create=button("Criar perfil",false);create.setTag("login-create");create.setOnClickListener(v->{if(!busy)showRegister();});
        addFeedback();done(password);
    }
    private void showRegister(){
        step(REGISTER,"Criar perfil","Leva um minuto. Sua coleção fica salva na sua conta.");
        name=field("NOME DO PERFIL","Nome do perfil",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS,40);
        username=field("USUÁRIO","Usuário",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,24);
        email=field("E-MAIL","E-mail",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,254);
        password=secret("SENHA","Senha (mínimo 12 caracteres)");
        confirmation=secret("CONFIRMAR SENHA","Confirmar senha");
        submit=button("Criar meu perfil",true);submit.setOnClickListener(v->submit());
        addFeedback();back("Já tenho conta");done(confirmation);
    }
    /** Etapa do código: aparece sozinha depois do cadastro ou ao entrar numa conta ainda não confirmada. */
    void showCode(String address,String user,String pass,boolean keep,boolean justSent){
        pendingEmail=address;pendingUser=user;pendingPassword=pass;pendingRemember=keep;
        step(CODE,"Confirme seu e-mail","Digite o código que enviamos para:");
        TextView target=label(address,16,TEXT,true);I18n.skip(target);target.setTag("login-code-email");form.addView(target,params(-1,-2,0,0,0,14));
        code=field("CÓDIGO","Código",InputType.TYPE_CLASS_NUMBER,10);code.setTag("login-code");code.setTextSize(24);code.setLetterSpacing(.2f);code.setGravity(Gravity.CENTER);code.setSaveEnabled(false);
        submit=button("Confirmar e entrar",true);submit.setOnClickListener(v->confirm());
        addFeedback();feedback.setText("Não chegou? Olhe também a caixa de spam.");
        resend=link("");resend.setTag("login-code-resend");form.addView(resend,params(-1,48,0,0,0,0));resend.setOnClickListener(v->resend());resendAt=justSent?System.currentTimeMillis()+60000:0;updateResend();
        back("Voltar para entrar");done(code);code.requestFocus();
    }
    private void updateResend(){
        if(resend==null)return;removeCallbacks(resendTick);long left=(resendAt-System.currentTimeMillis()+999)/1000;boolean ready=left<=0&&!busy;
        resend.setEnabled(ready);resend.setTextColor(ready?LINK:MUTED);resend.setText(left<=0?"Reenviar código":String.format(java.util.Locale.ROOT,"Reenviar código em %d s",left));
        if(left>0)postDelayed(resendTick,1000);
    }
    private void resend(){
        if(busy||mode!=CODE||System.currentTimeMillis()<resendAt)return;busy(true);feedback.setText("Enviando…");
        NativeAuthFlow.resend(pendingEmail,(ok,message)->{if(!isAttachedToWindow()||mode!=CODE)return;busy(false);if(ok)resendAt=System.currentTimeMillis()+60000;feedback.setText(ok?"Código reenviado. Use o mais recente.":message);updateResend();});
    }
    private void confirm(){
        if(busy)return;String value=code.getText().toString().trim();if(value.length()<6){feedback.setText("Digite o código completo.");return;}
        busy(true);feedback.setText("Verificando…");
        NativeAuthFlow.finish(pendingEmail,value,false,null,(ok,message)->{
            if(!isAttachedToWindow()||mode!=CODE)return;
            if(!ok){busy(false);code.setText("");feedback.setText(message);updateResend();return;}
            feedback.setText("Entrando…");new SupabaseAuthClient().signIn(pendingUser,pendingPassword,pendingRemember,(entered,detail)->{
                if(!isAttachedToWindow())return;busy=false;String user=pendingUser;forget();
                if(entered)((MainActivity)getContext()).openProfile();else{showSignIn(user);feedback.setText("E-mail confirmado. Você já pode entrar.");}});});
    }
    private void forget(){pendingEmail=pendingUser=pendingPassword="";}
    private void submit(){
        if(busy)return;boolean registering=mode==REGISTER;String user=username.getText().toString().trim(),pass=password.getText().toString();
        String error=registering?AuthInput.registration(name.getText().toString(),user,email.getText().toString(),pass,confirmation.getText().toString()):AuthInput.login(user,pass);
        if(!error.isEmpty()){feedback.setText(error);return;}
        busy(true);feedback.setText(registering?"Criando seu perfil…":"Entrando…");SupabaseAuthClient client=new SupabaseAuthClient();
        if(registering){String address=email.getText().toString().trim();client.signUp(name.getText().toString().trim(),user,address,pass,(ok,message)->complete(client,ok,message,address,user,pass,true,true));}
        else{boolean keep=remember.isChecked();client.signIn(user,pass,keep,(ok,message)->complete(client,ok,message,client.confirmationEmail,user,pass,keep,false));}
    }
    private void complete(SupabaseAuthClient client,boolean ok,String message,String address,String user,String pass,boolean keep,boolean justSent){
        // Ignore a result belonging to a login screen the activity has already left.
        if(!isAttachedToWindow())return;busy(false);
        if(ok){password.setText("");if(confirmation!=null)confirmation.setText("");((MainActivity)getContext()).openProfile();return;}
        if(client.confirmationPending&&!address.isEmpty()){showCode(address,user,pass,keep,justSent);return;}
        feedback.setText(message);
        if(client.confirmationPending)AuthCodeSheet.show(getContext(),"",false);
    }
    private void busy(boolean value){
        busy=value;for(View v:new View[]{username,password,name,email,confirmation,code,remember,submit})if(v!=null)v.setEnabled(!value);submit.setAlpha(value?.6f:1);
    }
    boolean back(){if(mode==SIGN_IN||busy)return mode!=SIGN_IN;String user=mode==CODE?pendingUser:"";forget();showSignIn(user);return true;}
    private void recovery(){
        NativeSheet sheet=new NativeSheet(getContext(),"Recuperar senha");EditText address=NativeSheet.input(getContext(),"E-mail da conta",254);address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);sheet.body.addView(address);
        TextView state=NativeSheet.text(getContext(),"",13,MUTED);sheet.body.addView(state);Button send=new Button(getContext());send.setText("Enviar e-mail de recuperação");AppStyle.button(send,true);sheet.body.addView(send);
        send.setOnClickListener(v->{String mail=address.getText().toString().trim();if(!android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches()){state.setText("Informe um e-mail válido.");return;}send.setEnabled(false);sheet.busy(true);new SupabaseAuthClient().recover(mail,(ok,msg)->{sheet.busy(false);send.setEnabled(!ok);state.setText(msg);if(ok){sheet.dialog.dismiss();AuthCodeSheet.show(getContext(),mail,true);}});});Button already=new Button(getContext());already.setText("Já recebi o e-mail");AppStyle.button(already,false);sheet.body.addView(already);already.setOnClickListener(v->{String mail=address.getText().toString();sheet.dialog.dismiss();AuthCodeSheet.show(getContext(),mail,true);});sheet.show();
    }
    private EditText field(String caption,String hint,int input,int max){EditText field=input(caption,hint,input,max);form.addView(field,params(-1,-2,0,0,0,10));return field;}
    private EditText secret(String caption,String hint){
        FrameLayout box=new FrameLayout(getContext());form.addView(box,params(-1,-2,0,0,0,10));
        EditText field=input(caption,hint,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,0);field.setSaveEnabled(false);field.setPadding(dp(16),0,dp(56),0);field.setTransformationMethod(PasswordTransformationMethod.getInstance());box.addView(field,new LayoutParams(-1,-2));
        ImageButton eye=new ImageButton(getContext());eye.setBackgroundResource(android.R.color.transparent);eye.setPadding(dp(13),dp(13),dp(13),dp(13));eye.setScaleType(ImageView.ScaleType.FIT_XY);box.addView(eye,new LayoutParams(dp(48),dp(48),Gravity.END|Gravity.CENTER_VERTICAL));
        Runnable paint=()->{boolean hidden=field.getTransformationMethod()!=null;eye.setImageDrawable(new LineIcon(hidden?LineIcon.EYE:LineIcon.EYE_OFF,MUTED));eye.setContentDescription(hidden?"Mostrar senha":"Ocultar senha");};paint.run();
        eye.setOnClickListener(v->{int at=field.getSelectionEnd();field.setTransformationMethod(field.getTransformationMethod()!=null?null:PasswordTransformationMethod.getInstance());field.setSelection(Math.max(0,at));paint.run();});
        return field;
    }
    private EditText input(String caption,String hint,int input,int max){
        EditText field=new EditText(getContext());field.setSingleLine(true);field.setInputType(input);field.setTypeface(Typeface.DEFAULT);field.setTextSize(16);field.setTextColor(TEXT);field.setHintTextColor(MUTED);field.setMinHeight(dp(Math.max(56,ResponsivePolicy.controlHeight(getResources().getConfiguration().fontScale))));field.setPadding(dp(16),0,dp(16),0);field.setContentDescription(caption);field.setHint(hint);if(max>0)field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});
        StateListDrawable background=new StateListDrawable();background.addState(new int[]{android.R.attr.state_focused},shape(FIELD,ACCENT));background.addState(new int[]{},shape(FIELD,LINE));field.setBackground(background);
        field.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        if(android.os.Build.VERSION.SDK_INT>=26&&!caption.equals("CÓDIGO"))field.setAutofillHints(caption.equals("USUÁRIO")?View.AUTOFILL_HINT_USERNAME:caption.equals("E-MAIL")?View.AUTOFILL_HINT_EMAIL_ADDRESS:caption.contains("SENHA")?View.AUTOFILL_HINT_PASSWORD:View.AUTOFILL_HINT_NAME);
        return field;
    }
    private void done(EditText last){last.setImeOptions(EditorInfo.IME_ACTION_DONE);last.setOnEditorActionListener((v,action,event)->{if(action!=EditorInfo.IME_ACTION_DONE)return false;submit.performClick();return true;});}
    private Button button(String value,boolean primary){
        Button b=new Button(getContext());b.setText(value);b.setAllCaps(false);b.setTextSize(16);b.setTypeface(null,Typeface.BOLD);b.setTextColor(primary?ON_ACCENT:TEXT);b.setStateListAnimator(null);b.setMinHeight(dp(Math.max(56,ResponsivePolicy.controlHeight(getResources().getConfiguration().fontScale))));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(primary?0x3306201c:0x33ffffff),primary?shape(ACCENT,ACCENT):shape(0,OUTLINE),shape(0xffffffff,0xffffffff)));form.addView(b,params(-1,-2,0,0,0,10));return b;
    }
    private void addFeedback(){feedback=label("",14,SOFT,false);feedback.setTag("login-feedback");feedback.setGravity(Gravity.CENTER);feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);form.addView(feedback,params(-1,-2,0,2,0,6));}
    private void back(String value){TextView v=link(value);v.setTag("login-back");form.addView(v,params(-1,48,0,0,0,0));v.setOnClickListener(x->back());}
    private TextView link(String value){TextView v=label(value,14,LINK,true);v.setGravity(Gravity.CENTER);v.setClickable(true);v.setFocusable(true);v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),null,shape(0xffffffff,0xffffffff)));return v;}
    private TextView label(String value,int size,int color,boolean bold){TextView v=new TextView(getContext());v.setText(value);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(null,Typeface.BOLD);return v;}
    private GradientDrawable shape(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));d.setStroke(Math.max(1,dp(1)),stroke);return d;}
    private LinearLayout.LayoutParams params(int width,int height,int left,int top,int right,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(width<0?width:dp(width),height<0?height:dp(height));p.setMargins(dp(left),dp(top),dp(right),dp(bottom));return p;}
    private int dp(int value){return NativeSheet.dp(getContext(),value);}
}
