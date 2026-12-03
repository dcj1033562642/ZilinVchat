package io.github.zilinhero.zilinvchat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import android.util.Log;

/** Exact Play 3202 upstream read paths. Only called after explicit batch action.
 * No guessed message IDs, synthetic callbacks, direct SQL writes or page launches.
 */
final class PlayAggregateUpstream {
    private static final String TAG="ZilinVchat";
    private final Method officialStore, officialList, officialCount, officialRead;
    private final Field messageId, messageStatus;
    private final Class<?> itemClass;
    private final Field bridgeSingleton, bridgeReady, modelReady, callbackSingleton, digestText, digestFlag;
    private final Method managerGetter, enter, modelGetter, noticeManagerGetter, noticeCount, repositoryGetter, batchRead;
    private final Class<?> repositoryApi, repositoryImpl;
    private final Field modelNotice, modelArticle, modelDetail, detailCount;
    private final boolean official, service;

    PlayAggregateUpstream(ClassLoader loader, boolean official, boolean service) throws ReflectiveOperationException {
        this.official=official; this.service=service;
        if (official) {
            Class<?> storage=Class.forName("com.tencent.mm.storage.h2",false,loader);
            Class<?> provider=Class.forName("r61.p3",false,loader);
            officialStore=method(provider,"Yj",storage,true);
            officialList=method(storage,"a",List.class,false);
            officialCount=method(storage,"d",int.class,false);
            officialRead=method(storage,"Z0",void.class,false,List.class);
            itemClass=Class.forName("com.tencent.mm.storage.s1",false,loader);
            Class<?> base=Class.forName("ln.m1",false,loader);
            if (!base.isAssignableFrom(itemClass)) throw new NoSuchFieldException("timeline base");
            messageId=field(base,"field_msgId",long.class,false);
            messageStatus=field(base,"field_status",int.class,false);
        } else {
            officialStore=officialList=officialCount=officialRead=null;
            messageId=messageStatus=null; itemClass=null;
        }
        if (service) {
            Class<?> bridge=Class.forName("uy.u3",false,loader);
            Class<?> manager=Class.forName("com.tencent.wechat.aff.brand_service.y",false,loader);
            Class<?> callbackType=Class.forName("com.tencent.wechat.aff.brand_service.l",false,loader);
            Class<?> callback=Class.forName("ux.a0",false,loader);
            Class<?> digest=Class.forName("ux.p0",false,loader);
            Class<?> model=Class.forName("com.tencent.wechat.mm.brand_service.m",false,loader);
            Class<?> detail=Class.forName("com.tencent.wechat.mm.brand_service.e0",false,loader);
            if (!callbackType.isAssignableFrom(callback)) throw new NoSuchFieldException("native callback type");
            bridgeSingleton=field(bridge,"a",bridge,true);
            bridgeReady=field(bridge,"e",boolean.class,true);
            modelReady=field(bridge,"i",boolean.class,true);
            callbackSingleton=field(callback,"a",callback,true);
            digestText=field(digest,"n",String.class,true);
            digestFlag=field(digest,"o",boolean.class,true);
            managerGetter=method(bridge,"b",manager,false);
            enter=method(manager,"m",void.class,false,int.class,long.class,callbackType);
            modelGetter=method(bridge,"a",model,false);
            Class<?> noticeManager=Class.forName("com.tencent.wechat.mm.brand_service.s0",false,loader);
            noticeManagerGetter=method(bridge,"c",noticeManager,false);
            noticeCount=method(noticeManager,"e",long.class,false);
            repositoryApi=Class.forName("wx.j",false,loader);
            repositoryImpl=Class.forName("ux.r0",false,loader);
            Class<?> serviceLocator=Class.forName("kj5.n0",false,loader);
            Class<?> serviceType=Class.forName("kj5.m",false,loader);
            if(!repositoryApi.isAssignableFrom(repositoryImpl) || !serviceType.isAssignableFrom(repositoryImpl))
                throw new NoSuchMethodException("notice repository type");
            repositoryGetter=method(serviceLocator,"c",serviceType,true,Class.class);
            batchRead=method(repositoryImpl,"Hj",void.class,false,long.class);
            modelNotice=field(model,"h",int.class,false);
            modelArticle=field(model,"g",int.class,false);
            modelDetail=field(model,"d",detail,false);
            detailCount=field(detail,"d",int.class,false);
        } else {
            bridgeSingleton=bridgeReady=modelReady=callbackSingleton=digestText=digestFlag=null;
            managerGetter=enter=modelGetter=noticeManagerGetter=noticeCount=repositoryGetter=batchRead=null;
            repositoryApi=repositoryImpl=null;
            modelNotice=modelArticle=modelDetail=detailCount=null;
        }
    }
    private static Method method(Class<?> owner,String name,Class<?> result,boolean stat,Class<?>... args) throws ReflectiveOperationException {
        Method m=owner.getDeclaredMethod(name,args);
        if (m.getReturnType()!=result || Modifier.isStatic(m.getModifiers())!=stat) throw new NoSuchMethodException("upstream signature: "+name);
        m.setAccessible(true); return m;
    }
    private static Field field(Class<?> owner,String name,Class<?> type,boolean stat) throws ReflectiveOperationException {
        Field f=owner.getDeclaredField(name);
        if(f.getType()!=type || Modifier.isStatic(f.getModifiers())!=stat) throw new NoSuchFieldException("upstream field: "+name);
        f.setAccessible(true); return f;
    }
    /** Host's own unread list: status !=4 OR silentFoldMsgReadStatus=1.
     * Only select ordinary unread items (the observed setHasRead(...,false) path).
     * Abort on a changing count, invalid IDs or more than 1000 items.
     */
    final class OfficialBatch {
        final Object store;
        final List<Long> ids;
        OfficialBatch(Object store,List<Long> ids) {this.store=store;this.ids=ids;}
        void apply() throws ReflectiveOperationException {
            if(!ids.isEmpty()) officialRead.invoke(store,ids);
            Log.i(TAG,"READ_AGG_UPSTREAM_DISPATCH group=officialaccounts items="+ids.size());
        }
    }
    OfficialBatch prepareOfficial() throws ReflectiveOperationException {
        Object store=officialStore.invoke(null);
        if(store==null) throw new IllegalStateException("timeline store not ready");
        int count=(Integer)officialCount.invoke(store);
        if(count<0 || count>1000) throw new IllegalStateException("timeline count out of range");
        if(count==0) return new OfficialBatch(store,new ArrayList<>());
        Object rows=officialList.invoke(store);
        if(!(rows instanceof List<?>)) throw new IllegalStateException("timeline list unavailable");
        LinkedHashSet<Long> ids=new LinkedHashSet<>();
        for(Object row:(List<?>)rows) {
            if(!itemClass.isInstance(row)) throw new IllegalStateException("timeline row type");
            if(messageStatus.getInt(row)==4) continue;
            long id=messageId.getLong(row);
            if(id<=0 || !ids.add(id) || ids.size()>1000) throw new IllegalStateException("timeline ids invalid");
        }
        if(ids.size()!=count) throw new IllegalStateException("timeline count changed");
        return new OfficialBatch(store,new ArrayList<>(ids));
    }
    final class ServiceBatch {
        final Object manager, callback, repository, noticeManager;
        final long digest;
        ServiceBatch(Object manager,Object callback,long digest,Object repository,Object noticeManager) {
            this.manager=manager;this.callback=callback;this.digest=digest;this.repository=repository;this.noticeManager=noticeManager;
        }
        void apply() throws ReflectiveOperationException {
            long seconds=System.currentTimeMillis()/1000L;
            if(seconds<=0 || seconds>Integer.MAX_VALUE) throw new IllegalStateException("enter time out of range");
            // Preflight the actual notification counter before any mutation.
            long count=(Long)noticeCount.invoke(noticeManager);
            if(count<0) throw new IllegalStateException("notice count unavailable");
            enter.invoke(manager,(int)seconds,digest,callback);
            Log.i(TAG,"READ_AGG_UPSTREAM_DISPATCH group=service_officialaccounts digestKind="+(digest>0?"positive":"zero"));
            if(count>0) {
                // Exact host batch-read sentinel from chatting.component.j0/k0; not a fabricated message ID.
                batchRead.invoke(repository,2147483647L);
                Log.i(TAG,"READ_AGG_SERVICE_BATCH_DISPATCH countBefore="+count+" hostSentinel=true");
            } else Log.i(TAG,"READ_AGG_SERVICE_BATCH_SKIP countBefore=0");
        }
    }
    ServiceBatch prepareService() throws ReflectiveOperationException {
        Object bridge=bridgeSingleton.get(null);
        if(bridge==null || !bridgeReady.getBoolean(null) || !modelReady.getBoolean(null)) throw new IllegalStateException("native manager not initialized");
        Object manager=managerGetter.invoke(bridge), callback=callbackSingleton.get(null);
        if(manager==null || callback==null) throw new IllegalStateException("native manager/callback unavailable");
        // Same digest selection as ux.k2: if the notification flag is true, use zero;
        // otherwise parse the live digest string, with absent/negative values normalized to zero.
        long digest=0;
        if(!digestFlag.getBoolean(null)) {
            String text=(String)digestText.get(null);
            if(text!=null) try {digest=Math.max(0,Long.parseLong(text));} catch(NumberFormatException ignored) {}
        }
        Object repository=repositoryGetter.invoke(null,repositoryApi);
        Object noticeManager=noticeManagerGetter.invoke(bridge);
        if(!repositoryImpl.isInstance(repository) || noticeManager==null)
            throw new IllegalStateException("notification repository unavailable");
        return new ServiceBatch(manager,callback,digest,repository,noticeManager);
    }
    /** Verify actual upstream counters without changing them. */
    boolean verify() {
        try {
            boolean ok=true;
            if(official) {
                Object store=officialStore.invoke(null);
                int count=store==null?-1:(Integer)officialCount.invoke(store);
                Log.i(TAG,"READ_AGG_UPSTREAM_VERIFY group=officialaccounts count="+count);
                ok=count==0;
            }
            if(service) {
                Object bridge=bridgeSingleton.get(null);
                Object model=bridge!=null && bridgeReady.getBoolean(null) && modelReady.getBoolean(null)?modelGetter.invoke(bridge):null;
                Object detail=model==null?null:modelDetail.get(model);
                int ordinary=detail==null?-1:detailCount.getInt(detail);
                int article=model==null?-1:modelArticle.getInt(model), notice=model==null?-1:modelNotice.getInt(model);
                Log.i(TAG,"READ_AGG_UPSTREAM_VERIFY group=service_officialaccounts ordinary="+ordinary+" article="+article+" notice="+notice);
                Object nativeNotice=bridge!=null && bridgeReady.getBoolean(null) && modelReady.getBoolean(null)?noticeManagerGetter.invoke(bridge):null;
                long rawNotice=nativeNotice==null?-1:(Long)noticeCount.invoke(nativeNotice);
                Log.i(TAG,"READ_AGG_SERVICE_RAW_NOTICE count="+rawNotice);
                ok=ok && ordinary==0 && article==0 && notice==0 && rawNotice==0;
            }
            return ok;
        } catch(Throwable t) {
            Log.w(TAG,"READ_AGG_UPSTREAM_VERIFY_UNAVAILABLE type="+t.getClass().getSimpleName()); return false;
        }
    }
}
