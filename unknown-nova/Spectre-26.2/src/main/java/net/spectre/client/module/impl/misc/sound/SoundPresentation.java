package net.spectre.client.module.impl.misc.sound;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Shared privacy-safe text for cards, history previews and chat; raw evidence is never interpolated. */
public final class SoundPresentation {
    private SoundPresentation() { }
    public static String[] lines(SoundDetectorSettings settings,SoundIncident incident,boolean hideNames,double px,double py,double pz,long now) {
        String actor=switch(incident.actor()) {
            case SELF -> "Own activity";case NON_PLAYER -> "Non-player";case UNKNOWN -> "Actor unknown";
            case PLAYER -> hideNames?"Identified player":incident.actorName();
        };
        Map<String,String> fields=new LinkedHashMap<>();
        fields.put("event",incident.label());fields.put("actor",settings.showActor?actor:"");
        fields.put("score",Integer.toString(incident.score()));fields.put("count",settings.showCount?Integer.toString(incident.count()):"");
        fields.put("reason",settings.showReason?incident.reason():"");fields.put("category",incident.category());
        fields.put("age",settings.showAge?String.format(Locale.ROOT,"%.1fs",Math.max(0,now-incident.lastNanos())/1e9):"");
        boolean located=incident.located();double dx=incident.x()-px,dy=incident.y()-py,dz=incident.z()-pz;
        fields.put("distance",located&&settings.showDistance?String.format(Locale.ROOT,"%.0fm",Math.sqrt(dx*dx+dy*dy+dz*dz)):"");
        fields.put("direction",located&&settings.showDirection?direction(dx,dz):"");
        fields.put("height",located&&settings.showHeight?(dy>2?"Above":dy < -2?"Below":"Level"):"");
        fields.put("coordinates",located&&!settings.hideCoordinates&&settings.showCoordinates?String.format(Locale.ROOT,"%.0f, %.0f, %.0f",incident.x(),incident.y(),incident.z()):"");
        String title=template(settings.titleTemplate,fields),detail=template(settings.detailTemplate,fields);
        if(!settings.compact) {
            for(String key:new String[]{"distance","direction","height","coordinates","count","age"}) {
                String value=fields.get(key);
                if(!value.isEmpty()&&!settings.detailTemplate.contains("{"+key+"}"))detail+=(detail.isBlank()?"":" · ")+(key.equals("count")?"x":"")+value;
            }
        }
        return new String[]{title,limit(detail)};
    }
    private static String direction(double x,double z){if(Math.abs(x)<1&&Math.abs(z)<1)return "Here";return Math.abs(x)>Math.abs(z)?(x>0?"East":"West"):(z>0?"South":"North");}
    private static String template(String text,Map<String,String> fields){String result=text;for(var entry:fields.entrySet())result=result.replace("{"+entry.getKey()+"}",entry.getValue());return limit(result);}
    private static String limit(String text){return text.replace('\n',' ').replace('\r',' ').replace('\t',' ').substring(0,Math.min(512,text.length()));}
}
