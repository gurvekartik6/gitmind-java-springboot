package com.GitMind.backend.ai;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
/** Conservative allowlist and secret screening; not a substitute for a dedicated secret scanner. */
public final class CodePolicy {
    private CodePolicy(){}
    private static final Set<String> EXT=Set.of("java","kt","py","js","jsx","ts","tsx","go","rs","c","cpp","h","hpp","cs","rb","php","sql","md","html","css","vue","svelte","swift","scala","sh");
    private static final Pattern SECRET=Pattern.compile("(?i)(-----BEGIN [A-Z ]*PRIVATE KEY-----|gh[pousr]_[a-z0-9_]{20,}|github_pat_[a-z0-9_]{20,}|AIza[a-z0-9_-]{30,}|AKIA[A-Z0-9]{16}|(?:password|passwd|api[_-]?key|client[_-]?secret|access[_-]?token)\\s*[:=]\\s*[\"']?[^\\s\"']{8,})");
    public static boolean eligible(String path,long size,int max){String p=path.toLowerCase(Locale.ROOT);if(size<=0||size>max||p.contains("secret")||p.contains("credential")||p.contains(".env")||p.contains("/vendor/")||p.startsWith("vendor/")||p.contains("node_modules/")||p.contains("/target/")||p.startsWith("target/")||p.contains("/dist/")||p.startsWith("dist/")||p.contains("lock.")||p.endsWith(".min.js"))return false;int dot=p.lastIndexOf('.');return dot>=0&&EXT.contains(p.substring(dot+1));}
    public static boolean safe(String text){return !SECRET.matcher(text).find();}
}
