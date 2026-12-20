package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.*;
import android.widget.*;

/** Login e cadastro: paisagem do tema no topo e o formulário num painel inferior com Entrar / Criar perfil. */
public final class LoginView extends FrameLayout {
    private static final int TEXT=0xfff5f3fc,MUTED=0xffaaa6ba;
    private final LinearLayout form;
    private LinearLayout fields;
    private final ScrollView scroll;
    private EditText username,password,name,email,confirmation;
    private TextView feedback;
    private Button submit;
    private CheckBox remember;
    private boolean registering,busy;
    private final LinearLayout tabs;
    private final TextView heading,subheading;
    public LoginView(Context c){
        super(c);
        // Fundo: a paisagem do tema escolhido (temas vivos). Se a conta tiver uma imagem de login, ela entra por cima, escurecida.
        setBackground(new ThemeScene(c));
        ImageView wallpaper=new ImageView(c);wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);addView(wallpaper,new LayoutParams(-1,-1));
        View shade=new View(c);shade.setBackgroundColor(0);addView(shade,new LayoutParams(-1,-1));
        scroll=new ScrollView(c);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);scroll.setClipToPadding(false);addView(scroll,new LayoutParams(-1,-1));
        LinearLayout outside=new LinearLayout(c);outside.setOrientation(LinearLayout.VERTICAL);outside.setGravity(Gravity.CENTER_HORIZONTAL);scroll.addView(outside,new ScrollView.LayoutParams(-1,-1));
        int width=Math.min(getResources().getDisplayMetrics().widthPixels,dp(560));
        // Topo: marca sobre a paisagem.
        LinearLayout hero=new LinearLayout(c);hero.setTag("login-hero");hero.setOrientation(LinearLayout.VERTICAL);hero.setGravity(Gravity.CENTER);hero.setPadding(dp(28),dp(36),dp(28),dp(28));hero.setMinimumHeight(Math.round(getResources().getDisplayMetrics().heightPixels*.30f));
        outside.addView(hero,new LinearLayout.LayoutParams(width,0,1));
        ImageView logo=new ImageView(c);logo.setImageResource(R.drawable.app_logo);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setContentDescription("Caverna dos CLTs");hero.addView(logo,new LinearLayout.LayoutParams(dp(84),dp(84)));
        TextView brandName=label("Caverna dos CLTs",32,NativeTheme.text(c),true);brandName.setGravity(Gravity.CENTER);hero.addView(brandName,params(-1,-2,0,16,0,6));
        TextView tagline=label("Jogos, filmes, séries e animes, com os amigos.",15,NativeTheme.muted(c),false);tagline.setGravity(Gravity.CENTER);hero.addView(tagline,params(-1,-2,0,0,0,0));
        // Painel inferior com o formulário.
        LinearLayout panel=new LinearLayout(c);panel.setTag("login-panel");panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(24),dp(22),dp(24),dp(28));
        GradientDrawable sheetBg=new GradientDrawable();sheetBg.setColor((NativeTheme.panel(c)&0xffffff)|0xf2000000);float r=dp(28);sheetBg.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});sheetBg.setStroke(Math.max(1,dp(1)),NativeTheme.border(c));panel.setBackground(sheetBg);
        outside.addView(panel,new LinearLayout.LayoutParams(width,-2));
        View grip=new View(c);grip.setBackground(round(NativeTheme.border(c),99,NativeTheme.border(c)));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(dp(40),dp(4));gp.gravity=Gravity.CENTER_HORIZONTAL;gp.setMargins(0,0,0,dp(18));panel.addView(grip,gp);
        tabs=new LinearLayout(c);tabs.setTag("login-tabs");tabs.setPadding(dp(4),dp(4),dp(4),dp(4));tabs.setBackground(AppStyle.shape(tabs,NativeTheme.panelDark(c),16));panel.addView(tabs,params(-1,-2,0,0,0,18));
        heading=label("",22,NativeTheme.text(c),true);panel.addView(heading,params(-1,-2,0,0,0,4));
        subheading=label("",13,NativeTheme.muted(c),false);panel.addView(subheading,params(-1,-2,0,0,0,16));
        form=new LinearLayout(c);form.setOrientation(LinearLayout.VERTICAL);panel.addView(form,new LinearLayout.LayoutParams(-1,-2));
        showForm(false);new SupabaseAuthClient().loginBackground(wallpaper,dim->shade.setBackgroundColor((Math.round(Math.max(60,dim)*255f/100)<<24)|(NativeTheme.backgroundEnd(c)&0xffffff)));
    }
    private void tabs(boolean registration){
        tabs.removeAllViews();String[] names={"Entrar","Criar perfil"};
        for(int i=0;i<2;i++){boolean selected=(i==1)==registration;boolean target=i==1;TextView tab=label(names[i],14,selected?NativeTheme.onAccent(getContext()):NativeTheme.muted(getContext()),selected);tab.setGravity(Gravity.CENTER);tab.setTag(i==0?"login-tab-signin":"login-tab-register");tab.setSelected(selected);tab.setMinHeight(dp(44));
            if(selected)tab.setBackground(AppStyle.shape(tab,NativeTheme.accent(getContext()),12));tab.setClickable(true);tab.setFocusable(true);tab.setContentDescription(names[i]+(selected?", selecionado":""));tab.setOnClickListener(v->{if(registering!=target)showForm(target);});
            tabs.addView(tab,new LinearLayout.LayoutParams(0,-2,1));}
        heading.setText(registration?"Criar meu perfil":"Bem-vindo de volta");subheading.setText(registration?"Leva um minuto. Sua coleção fica salva na sua conta.":"Entre com sua conta");
    }
    private void showForm(boolean registration){
        if(busy)return;registering=registration;form.removeAllViews();tabs(registration);
        fields=new LinearLayout(getContext());fields.setOrientation(LinearLayout.VERTICAL);fields.setPadding(0,dp(4),0,dp(4));fields.setBackground(AppStyle.shape(fields,NativeTheme.panelDark(getContext()),18));form.addView(fields,params(-1,-2,0,0,0,14));
        if(registration)name=field("NOME DO PERFIL",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS,40);
        username=field("USUÁRIO",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,24);
        if(registration)email=field("E-MAIL",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,254);
        password=field("SENHA",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,0);password.setTransformationMethod(PasswordTransformationMethod.getInstance());
        if(registration){confirmation=field("CONFIRMAR SENHA",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,0);confirmation.setTransformationMethod(PasswordTransformationMethod.getInstance());}
        else {remember=new CheckBox(getContext());remember.setText("Permanecer logado neste aparelho");remember.setTextColor(NativeTheme.muted(getContext()));remember.setTextSize(13);remember.setButtonTintList(ColorStateList.valueOf(NativeTheme.accent(getContext())));remember.setChecked(true);form.addView(remember,params(-1,-2,0,0,0,16));}
        submit=new Button(getContext());submit.setText(registration?"Criar meu perfil":"Entrar");AppStyle.button(submit,true);form.addView(submit,params(-1,Math.max(52,ResponsivePolicy.controlHeight(getResources().getConfiguration().fontScale)),0,4,0,10));submit.setOnClickListener(v->submit());
        feedback=label("",13,NativeTheme.muted(getContext()),false);feedback.setGravity(Gravity.CENTER);feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);form.addView(feedback,params(-1,-2,0,0,0,12));
        if(!registration){LinearLayout links=new LinearLayout(getContext());links.setGravity(Gravity.CENTER);form.addView(links,params(-1,-2,0,0,0,0));
            TextView recovery=link("Esqueci minha senha");links.addView(recovery,new LinearLayout.LayoutParams(0,dp(48),1));recovery.setOnClickListener(v->{if(!busy)recovery();});
            TextView confirmEmail=link("Confirmar cadastro");links.addView(confirmEmail,new LinearLayout.LayoutParams(0,dp(48),1));confirmEmail.setOnClickListener(v->{if(!busy)AuthCodeSheet.show(getContext(),"",false);});}
        TextView language=link(I18n.english(getContext())?"🌐  Português":"🌐  English");I18n.skip(language);language.setTag("login-language");
        language.setContentDescription(I18n.english(getContext())?"Mudar idioma para português":"Switch language to English");form.addView(language,params(-1,48,0,4,0,0));
        language.setOnClickListener(v->{if(busy)return;I18n.set(getContext(),!I18n.english(getContext()));if(getContext() instanceof android.app.Activity)((android.app.Activity)getContext()).recreate();});
        password.setImeOptions(registration?android.view.inputmethod.EditorInfo.IME_ACTION_NEXT:android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        (registration?confirmation:password).setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){submit();return true;}return false;});
    }
    private void submit(){
        if(busy)return;String user=username.getText().toString().trim(),pass=password.getText().toString();
        String error=registering?AuthInput.registration(name.getText().toString(),user,email.getText().toString(),pass,confirmation.getText().toString()):AuthInput.login(user,pass);
        if(!error.isEmpty()){feedback.setText(error);return;}
        busy=true;submit.setEnabled(false);username.setEnabled(false);password.setEnabled(false);feedback.setText(registering?"Criando seu perfil…":"Entrando…");
        if(registering){name.setEnabled(false);email.setEnabled(false);confirmation.setEnabled(false);new SupabaseAuthClient().signUp(name.getText().toString().trim(),user,email.getText().toString().trim(),pass,(ok,msg)->complete(ok,msg));}
        else{remember.setEnabled(false);new SupabaseAuthClient().signIn(user,pass,remember.isChecked(),(ok,msg)->complete(ok,msg));}
    }
    private void complete(boolean ok,String message){
        // Ignore a result belonging to a login screen the activity has already left.
        if(!isAttachedToWindow())return;busy=false;submit.setEnabled(true);username.setEnabled(true);password.setEnabled(true);if(registering){name.setEnabled(true);email.setEnabled(true);confirmation.setEnabled(true);}else remember.setEnabled(true);feedback.setText(message);
        if(registering&&!ok&&message.contains("Confira seu e-mail")){String address=email.getText().toString();showForm(false);AuthCodeSheet.show(getContext(),address,false);return;}
        if(ok){password.setText("");if(confirmation!=null)confirmation.setText("");((MainActivity)getContext()).openProfile();}
    }
    boolean back(){if(registering&&!busy){showForm(false);return true;}return false;}
    private void recovery(){
        NativeSheet sheet=new NativeSheet(getContext(),"Recuperar senha");EditText address=NativeSheet.input(getContext(),"E-mail da conta",254);address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);sheet.body.addView(address);
        TextView state=NativeSheet.text(getContext(),"",13,MUTED);sheet.body.addView(state);Button send=new Button(getContext());send.setText("Enviar e-mail de recuperação");AppStyle.button(send,true);sheet.body.addView(send);
        send.setOnClickListener(v->{String mail=address.getText().toString().trim();if(!android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches()){state.setText("Informe um e-mail válido.");return;}send.setEnabled(false);sheet.busy(true);new SupabaseAuthClient().recover(mail,(ok,msg)->{sheet.busy(false);send.setEnabled(!ok);state.setText(msg);if(ok){sheet.dialog.dismiss();AuthCodeSheet.show(getContext(),mail,true);}});});Button already=new Button(getContext());already.setText("Já recebi o e-mail");AppStyle.button(already,false);sheet.body.addView(already);already.setOnClickListener(v->{String mail=address.getText().toString();sheet.dialog.dismiss();AuthCodeSheet.show(getContext(),mail,true);});sheet.show();
    }
    private EditText field(String caption,int input,int max){
        if(fields.getChildCount()>0){View divider=new View(getContext());divider.setBackgroundColor(0x18ffffff);fields.addView(divider,params(-1,1,16,0,16,0));}
        EditText field=new EditText(getContext());field.setSingleLine(true);field.setInputType(input);if(caption.contains("SENHA"))field.setSaveEnabled(false);field.setTextSize(16);field.setTextColor(NativeTheme.textColor(field.getContext(),TEXT));field.setHintTextColor(NativeTheme.muted(getContext()));field.setPadding(dp(16),0,dp(16),0);field.setContentDescription(caption);field.setHint(caption.equals("USUÁRIO")?"Usuário":caption.equals("SENHA")?"Senha":caption.equals("E-MAIL")?"E-mail":caption.equals("CONFIRMAR SENHA")?"Confirmar senha":"Nome do perfil");if(max>0)field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});
        field.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        if(android.os.Build.VERSION.SDK_INT>=26)field.setAutofillHints(caption.equals("USUÁRIO")?View.AUTOFILL_HINT_USERNAME:caption.equals("E-MAIL")?View.AUTOFILL_HINT_EMAIL_ADDRESS:caption.contains("SENHA")?View.AUTOFILL_HINT_PASSWORD:View.AUTOFILL_HINT_NAME);
        fields.addView(field,params(-1,Math.max(56,ResponsivePolicy.controlHeight(getResources().getConfiguration().fontScale)),0,0,0,0));return field;
    }
    private TextView link(String value){TextView v=label(value,13,NativeTheme.light(getContext())?NativeTheme.accentDark(getContext()):NativeTheme.blend(NativeTheme.accent(getContext()),android.graphics.Color.WHITE,.35f),true);v.setGravity(Gravity.CENTER);v.setBackgroundResource(android.R.drawable.list_selector_background);v.setClickable(true);v.setFocusable(true);return v;}
    private void pill(LinearLayout parent,String value){TextView v=label(value,12,0xffddd9ed,false);v.setPadding(dp(10),dp(7),dp(10),dp(7));v.setBackground(round(0x14ffffff,24,0x22ffffff));parent.addView(v,params(-2,-2,0,0,8,0));}
    private TextView label(String value,int size,int color,boolean bold){TextView v=new TextView(getContext());v.setText(value);v.setTextSize(size);v.setTextColor(NativeTheme.textColor(v.getContext(),color));if(bold)v.setTypeface(null,Typeface.BOLD);return v;}
    private GradientDrawable round(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(NativeTheme.surfaceColor(getContext(),color));d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    private LinearLayout.LayoutParams params(int width,int height,int left,int top,int right,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(width<0?width:dp(width),height<0?height:dp(height));p.setMargins(dp(left),dp(top),dp(right),dp(bottom));return p;}
    private int dp(int value){return NativeSheet.dp(getContext(),value);}
}
