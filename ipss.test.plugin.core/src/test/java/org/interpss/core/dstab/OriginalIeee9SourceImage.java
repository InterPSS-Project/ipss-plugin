package org.interpss.core.dstab;

import java.lang.reflect.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.BaseDStabNetwork;

/** Cold-resolved test handles. snapshot() invokes no source getter/callback. */
final class OriginalIeee9SourceImage {
    private record Handle(String name,Object owner) { }
    private final List<Handle> handles=new ArrayList<>();
    OriginalIeee9SourceImage(BaseDStabNetwork<?,?> network)throws Exception {
        handles.add(new Handle("network",network));
        for(var bus:network.getBusList()) {
            handles.add(new Handle("bus/"+bus.getId(),bus));
            if(bus instanceof com.interpss.dstab.BaseDStabBus<?,?> b)
                for(var gen:b.getContributeGenList())handles.add(new Handle("gen/"+bus.getId()+"/"+gen.getId(),gen));
        }
        for(var branch:network.getBranchList())handles.add(new Handle("branch/"+branch.getId(),branch));
        for(int k=1;k<=3;k++) {
            String id="Bus"+k+"-mach1";var machine=network.getMachine(id);
            var exciter=machine.getExciter();var governor=machine.getGovernor();
            addData("machine/"+id,machine,"getMachData");
            addData("exciter/"+id,exciter,"getData");addData("governor/"+id,governor,"getData");
        }
    }
    private void addData(String name,Object owner,String getter)throws Exception {
        handles.add(new Handle(name,owner));
        try{Method method=owner.getClass().getMethod(getter);Object data=method.invoke(owner);if(data!=null)handles.add(new Handle(name+"/data",data));}
        catch(NoSuchMethodException absent){throw new IllegalStateException("Required cold configuration getter absent "+name+"/"+getter,absent);}
    }
    /** Source-backed lazy derived metadata reads only; no native dynamic
     * initialization, RHS, integration stage, or physical state setter. */
    static void primeMetadata(BaseDStabNetwork<?,?> network) {
        for(var bus:network.getBusList())if(bus instanceof com.interpss.dstab.BaseDStabBus<?,?> b) {
            b.getDynamicBusDeviceList();b.getDynLoadModelList();
            if(b.isLoad()){b.calNetLoadResults();b.getVoltage();}
        }
    }
    static Map<String,String> differences(Map<String,String> before,Map<String,String> after) {
        var keys=new TreeSet<String>();keys.addAll(before.keySet());keys.addAll(after.keySet());var delta=new TreeMap<String,String>();
        for(String key:keys)if(!Objects.equals(before.get(key),after.get(key)))delta.put(key,before.get(key)+" -> "+after.get(key));
        return Map.copyOf(delta);
    }
    Map<String,String> snapshot()throws IllegalAccessException {
        var out=new TreeMap<String,String>();
        for(var handle:handles) {
            out.put(handle.name+"/@owner",identity(handle.owner));
            for(Class<?> c=handle.owner.getClass();c!=null&&c!=Object.class;c=c.getSuperclass())
                for(Field f:c.getDeclaredFields()) {
                    if(Modifier.isStatic(f.getModifiers()))continue;f.setAccessible(true);Object value=f.get(handle.owner);
                    String key=handle.name+"/"+c.getName()+"/"+f.getName();
                    if(value==null)out.put(key,"null");
                    else if(value instanceof Double d)out.put(key,"double/"+Long.toHexString(Double.doubleToRawLongBits(d)));
                    else if(value instanceof Float a)out.put(key,"float/"+Integer.toHexString(Float.floatToRawIntBits(a)));
                    else if(value instanceof Number||value instanceof Boolean||value instanceof Character||value instanceof String||value instanceof Enum<?>)out.put(key,value.getClass().getName()+"/"+value);
                    else if(value instanceof Complex z)out.put(key,"complex/"+Long.toHexString(Double.doubleToRawLongBits(z.getReal()))+"/"+Long.toHexString(Double.doubleToRawLongBits(z.getImaginary())));
                    else if(value instanceof Collection<?> list)out.put(key,"members/"+list.stream().map(OriginalIeee9SourceImage::identity).toList());
                    else if(value.getClass().isArray()&&value.getClass().componentType().isPrimitive()) {
                        var parts=new ArrayList<String>();for(int n=0;n<Array.getLength(value);n++){Object a=Array.get(value,n);parts.add(a instanceof Double d?Long.toHexString(Double.doubleToRawLongBits(d)):String.valueOf(a));}out.put(key,"array/"+parts);
                    }else out.put(key,identity(value));
                }
        }
        return Map.copyOf(out);
    }
    static Map<String,String> coldMetadataDeltas(Map<String,String> before,Map<String,String> after) {
        var allowed=new TreeMap<String,String>();
        if(!before.keySet().equals(after.keySet()))throw new AssertionError("Source field roster changed during receiving");
        for(String key:before.keySet())if(!before.get(key).equals(after.get(key))) {
            if(!key.endsWith("/com.interpss.dstab.mach.impl.MachineImpl/cachedControllerLookupCount"))
                throw new AssertionError("Source physical/configuration field changed during cold receiving: "+key+" "+before.get(key)+" -> "+after.get(key));
            allowed.put(key,before.get(key)+" -> "+after.get(key));
        }
        return Map.copyOf(allowed);
    }
    private static String identity(Object value){return value==null?"null":value.getClass().getName()+"@"+Integer.toHexString(System.identityHashCode(value));}
}
