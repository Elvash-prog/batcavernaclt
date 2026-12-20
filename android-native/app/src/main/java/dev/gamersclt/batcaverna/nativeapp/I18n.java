package dev.gamersclt.batcaverna.nativeapp;

import android.app.AlertDialog;
import android.content.Context;
import android.text.Spanned;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Idioma da interface. O app é escrito em português; em inglês, os textos que aparecem na tela
 * (TextView, dicas e descrições de acessibilidade), diálogos e avisos são trocados pelo dicionário
 * compartilhado com o PC (assets/i18n-en.json). Conteúdo de usuários e descrições de jogos ficam
 * como estão: marque com {@link #skip(View)} ou {@link #whole(View)}.
 */
public final class I18n {
    private I18n(){}
    static final String PREF="ui_language";
    private static volatile Boolean english;
    private static volatile I18nTranslator translator;
    private static final Map<View,Boolean> SKIP=new WeakHashMap<>(),WHOLE=new WeakHashMap<>();
    private static final Map<TextView,String[]> SEEN=new WeakHashMap<>(); // [original, traduzido]
    private static final Map<Window,Boolean> WATCHED=new WeakHashMap<>();

    static Context context(Context c){return c!=null?c.getApplicationContext():AppContextHolder.context;}
    public static boolean english(Context c){
        Boolean e=english;if(e!=null)return e;
        Context app=context(c);if(app==null)return false;
        e="en".equals(SessionPreferences.get(app).getString(PREF,"pt"));english=e;return e;
    }
    public static boolean english(){return english(null);}
    public static void set(Context c,boolean en){SessionPreferences.get(context(c)).edit().putString(PREF,en?"en":"pt").apply();english=en;}
    /** Locale para números e datas: pt-BR ou inglês (dia/mês como no Brasil, nomes em inglês). */
    public static Locale locale(){return english()?Locale.UK:new Locale("pt","BR");}

    private static I18nTranslator translator(Context c){
        I18nTranslator t=translator;if(t!=null)return t;
        synchronized(I18n.class){
            if(translator!=null)return translator;
            Map<String,String> table=new HashMap<>();
            Context app=context(c);
            if(app!=null)try(InputStream in=app.getAssets().open("i18n-en.json")){
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
                JSONObject json=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
                for(Iterator<String> it=json.keys();it.hasNext();){String k=it.next();table.put(k,json.optString(k,""));}
            }catch(Exception ignored){}
            translator=new I18nTranslator(table);return translator;
        }
    }
    /** Texto no idioma escolhido; em português devolve como está. */
    public static String t(Context c,CharSequence text){if(text==null)return null;String s=text.toString();return english(c)?translator(c).translate(s):s;}
    public static String t(CharSequence text){return t(null,text);}
    public static String t(Context c,String format,Object... args){return t(c,String.format(locale(),format,args));}

    public static Toast toast(Context c,CharSequence text,int duration){return Toast.makeText(c,t(c,text),duration);}
    public static Toast toast(Context c,int res,int duration){return Toast.makeText(c,t(c,c.getString(res)),duration);}

    /** Não traduz este trecho (mensagens, posts, bios, nomes escolhidos por pessoas). */
    public static <V extends View> V skip(V v){if(v!=null)synchronized(SKIP){SKIP.put(v,true);}return v;}
    /** Só traduz a frase inteira (descrições do catálogo e textos longos). */
    public static <V extends View> V whole(V v){if(v!=null)synchronized(WHOLE){WHOLE.put(v,true);}return v;}

    /** Acompanha uma janela (atividade, diálogo ou folha) e traduz o que for aparecendo. */
    public static void watch(Window w){
        if(w==null||!english(w.getContext()))return;
        synchronized(WATCHED){if(WATCHED.containsKey(w))return;WATCHED.put(w,true);}
        View root=w.getDecorView();
        ViewTreeObserver.OnGlobalLayoutListener l=()->apply(root);
        root.getViewTreeObserver().addOnGlobalLayoutListener(l);
        root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            // Texto trocado sem mudar o tamanho não gera novo layout: confere de novo a cada quadro,
            // só nos TextView (barato: o tradutor guarda o resultado).
            @Override public boolean onPreDraw(){apply(root);return true;}
        });
        apply(root);
    }
    public static void apply(View v){if(v==null||!english(v.getContext()))return;walk(v,false);}
    private static boolean skipped(View v){synchronized(SKIP){return SKIP.containsKey(v);}}
    private static boolean wholeOnly(View v){synchronized(WHOLE){return WHOLE.containsKey(v);}}
    private static void walk(View v,boolean whole){
        if(skipped(v))return;
        whole=whole||wholeOnly(v);
        CharSequence d=v.getContentDescription();
        if(d!=null&&d.length()>0){String o=d.toString(),n=translator(v.getContext()).translate(o,0,whole);if(!n.equals(o))v.setContentDescription(n);}
        if(v instanceof TextView)text((TextView)v,whole);
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)walk(g.getChildAt(i),whole);}
    }
    private static void text(TextView v,boolean whole){
        I18nTranslator tr=translator(v.getContext());
        CharSequence hint=v.getHint();
        if(hint!=null&&hint.length()>0&&!(hint instanceof Spanned&&((Spanned)hint).getSpans(0,hint.length(),Object.class).length>0)){String o=hint.toString(),n=tr.translate(o,0,whole);if(!n.equals(o))v.setHint(n);}
        if(v instanceof EditText)return; // o que a pessoa digitou nunca é traduzido
        CharSequence cs=v.getText();if(cs==null||cs.length()==0)return;
        if(cs instanceof Spanned&&((Spanned)cs).getSpans(0,cs.length(),Object.class).length>0)return; // texto com estilo: fica como está
        String now=cs.toString();
        String[] seen;synchronized(SEEN){seen=SEEN.get(v);}
        if(seen!=null&&seen[1].equals(now))return;
        String out=tr.translate(now,0,whole);
        synchronized(SEEN){SEEN.put(v,new String[]{now,out});}
        if(!out.equals(now))v.setText(out);
    }
    /** Texto original (em português) de um TextView, para o código que decide algo pelo que está escrito. */
    public static String original(TextView v){if(v==null)return "";String now=String.valueOf(v.getText());String[] seen;synchronized(SEEN){seen=SEEN.get(v);}return seen!=null&&seen[1].equals(now)?seen[0]:now;}

    /** Traduz os itens de um menu suspenso antes de mostrar. */
    public static android.widget.PopupMenu menu(android.widget.PopupMenu m){if(english(null))for(int i=0;i<m.getMenu().size();i++){android.view.MenuItem it=m.getMenu().getItem(i);it.setTitle(t(it.getTitle()));}return m;}

    /** AlertDialog que já nasce acompanhado pelo tradutor. */
    public static final class Alert extends AlertDialog.Builder {
        public Alert(Context c){super(c);}
        public Alert(Context c,int theme){super(c,theme);}
        @Override public AlertDialog create(){AlertDialog d=super.create();watch(d.getWindow());return d;}
        @Override public AlertDialog show(){AlertDialog d=create();d.show();watch(d.getWindow());return d;}
    }
}
