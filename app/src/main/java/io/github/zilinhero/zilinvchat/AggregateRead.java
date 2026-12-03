package io.github.zilinhero.zilinvchat;

/** Common dispatch contract; each exact build owns its own reflection mapping. */
abstract class AggregateRead {
    abstract int expectedCalls();
    abstract boolean handles(String key);
    abstract boolean verifyUpstream();
    abstract boolean apply(Object store, String key) throws ReflectiveOperationException;
}
