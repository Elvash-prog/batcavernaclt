package dev.gamersclt.batcaverna.nativeapp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tradutor puro (sem Android), igual ao do PC: frase exata, padrões com {} e símbolos/números em volta. */
final class I18nTranslator {
    private static final Pattern SLOT=Pattern.compile("\\{[^}]*\\}");
    private static final Pattern SYMBOL=Pattern.compile("^([^\\p{L}\\p{N}]*?\\s*)([\\p{L}\\p{N}].*?)(\\s*[^\\p{L}\\p{N}%)»”\"'’]*)$",Pattern.DOTALL);
    private static final Pattern COUNT=Pattern.compile("^(.*?\\p{L}.*?)(\\s*(?:\\(\\d[\\d.,]*\\)|[·•:]\\s*\\d[\\d.,%]*))$");
    private static final Pattern OF=Pattern.compile("^(\\d[\\d.,]*%?) de (\\d[\\d.,]*%?)$");
    private static final Pattern SEPARATOR=Pattern.compile("(\\s*[·•]\\s*)");
    private static final Pattern LETTER=Pattern.compile("\\p{L}");
    private static final Pattern NUMBER=Pattern.compile("^[\\d.,%+]+$");

    private static final class Rule { Pattern re; String hint; List<String> slots=new ArrayList<>(); List<String> parts=new ArrayList<>(); int weight; boolean numeric; }
    private final Map<String,String> exact=new HashMap<>();
    private final List<Rule> rules=new ArrayList<>();
    private final Map<String,String> cache=new LinkedHashMap<String,String>(256,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>4000;}};

    I18nTranslator(Map<String,String> table){
        for(Map.Entry<String,String> e:table.entrySet()){
            String pt=e.getKey(),en=e.getValue();if(pt==null||pt.isEmpty()||en==null||en.isEmpty())continue;
            if(!SLOT.matcher(pt).find()){exact.put(pt,en);continue;}
            String literal=SLOT.matcher(pt).replaceAll("").replaceAll("\\s+"," ").trim();
            if(literal.replaceAll("[^\\p{L}]","").length()<3)continue;
            Rule r=new Rule();StringBuilder re=new StringBuilder("^");Matcher m=SLOT.matcher(pt);int at=0;String hint="";
            while(m.find()){String lit=pt.substring(at,m.start());if(lit.length()>hint.length())hint=lit;re.append(Pattern.quote(lit)).append("(.+?)");r.slots.add(m.group());at=m.end();}
            String tail=pt.substring(at);if(tail.length()>hint.length())hint=tail;re.append(Pattern.quote(tail)).append("$");
            r.re=Pattern.compile(re.toString(),Pattern.DOTALL);r.hint=hint;r.weight=literal.length();r.numeric=pt.matches("^\\{\\}\\s\\S+$");
            Matcher o=SLOT.matcher(en);at=0;while(o.find()){r.parts.add(en.substring(at,o.start()));r.parts.add(o.group());at=o.end();}r.parts.add(en.substring(at));
            rules.add(r);
        }
        java.util.Collections.sort(rules,(a,b)->b.weight-a.weight);
    }
    private String word(String s){String hit=exact.get(s);return hit!=null?hit:exact.get(s.replaceAll("\\s+"," "));}
    private String core(String text,int depth,boolean whole){
        String hit=word(text);if(hit!=null)return hit;
        // Rótulo em MAIÚSCULAS ("PLATAFORMA"): procura "Plataforma"/"plataforma" e devolve em maiúsculas.
        if(text.length()>2&&text.equals(text.toUpperCase(java.util.Locale.ROOT))&&!text.equals(text.toLowerCase(java.util.Locale.ROOT))){String low=text.toLowerCase(java.util.Locale.ROOT);String up=word(low.substring(0,1).toUpperCase(java.util.Locale.ROOT)+low.substring(1));if(up==null)up=word(low);if(up!=null)return up.toUpperCase(java.util.Locale.ROOT);}
        if(depth>2||whole)return null;
        for(Rule r:rules){
            if(!r.hint.isEmpty()&&!text.contains(r.hint))continue;
            Matcher m=r.re.matcher(text);if(!m.matches())continue;
            if(r.numeric&&!NUMBER.matcher(m.group(1)).matches())continue;
            List<String> plain=new ArrayList<>();Map<String,String> named=new HashMap<>();
            for(int i=0;i<r.slots.size();i++){String v=translate(m.group(i+1),depth+1,false);if("{}".equals(r.slots.get(i)))plain.add(v);else named.put(r.slots.get(i),v);}
            StringBuilder out=new StringBuilder();int k=0;
            for(String part:r.parts){if("{}".equals(part))out.append(k<plain.size()?plain.get(k++):"");else if(part.startsWith("{")&&part.endsWith("}")&&part.length()>2)out.append(named.containsKey(part)?named.get(part):part);else out.append(part);}
            return out.toString();
        }
        return null;
    }
    String translate(String text){return translate(text,0,false);}
    /** whole=true: só frase inteira (descrições e textos longos de terceiros). */
    String translate(String text,int depth,boolean whole){
        if(text==null)return null;
        String key=(whole?"\u0001":"")+text;
        if(depth==0){synchronized(cache){String c=cache.get(key);if(c!=null)return c;}}
        if(!LETTER.matcher(text).find())return text;
        String body=text.trim(),lead=text.substring(0,text.indexOf(body)),tail=text.substring(lead.length()+body.length());
        String out=core(body,depth,whole);
        if(out==null){Matcher m=SYMBOL.matcher(body);if(m.matches()&&(!m.group(1).isEmpty()||!m.group(3).isEmpty())){String inner=core(m.group(2),depth,whole);if(inner!=null)out=m.group(1)+inner+m.group(3);}}
        if(out==null&&!whole){Matcher m=COUNT.matcher(body);if(m.matches()){String inner=core(m.group(1),depth,false);if(inner!=null)out=inner+m.group(2);}}
        if(out==null&&!whole){Matcher m=OF.matcher(body);if(m.matches())out=m.group(1)+" of "+m.group(2);}
        if(out==null&&!whole&&depth<2&&(body.contains(" · ")||body.contains(" • ")||body.endsWith(" ·"))){
            Matcher m=SEPARATOR.matcher(body);StringBuilder b=new StringBuilder();int at=0;boolean changed=false;
            while(m.find()){String p=body.substring(at,m.start());String t=p.isEmpty()?p:translate(p,depth+1,false);if(!t.equals(p))changed=true;b.append(t).append(m.group());at=m.end();}
            String p=body.substring(at);String t=p.isEmpty()?p:translate(p,depth+1,false);if(!t.equals(p))changed=true;b.append(t);
            if(changed)out=b.toString();
        }
        if(out==null&&depth==0&&!whole&&body.matches("(?s).*[.!?]\\s+\\S.*")){
            String[] pieces=body.split("(?<=[.!?…])\\s+");
            if(pieces.length>1){boolean changed=false;StringBuilder b=new StringBuilder();for(String s:pieces){String t=core(s,depth+1,false);if(t!=null)changed=true;if(b.length()>0)b.append(' ');b.append(t!=null?t:s);}if(changed)out=b.toString();}
        }
        String result=out==null?text:lead+out+tail;
        if(depth==0){synchronized(cache){cache.put(key,result);}}
        return result;
    }
}
