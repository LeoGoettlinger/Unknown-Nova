package dev.unknownnova.core;

import java.util.*;

/** Client-thread set with mutation history, including iterator/removeIf changes and ABA edits. */
public final class RevisionSet<E> extends AbstractSet<E> {
    private final Thread owner=Thread.currentThread();
    private final Set<E> values=new LinkedHashSet<>();
    private long revision;
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    public long revision(){check();return revision;}
    @Override public int size(){check();return values.size();}
    @Override public boolean contains(Object value){check();return values.contains(value);}
    @Override public boolean add(E value){check();Objects.requireNonNull(value);boolean changed=values.add(value);if(changed)revision++;return changed;}
    @Override public boolean remove(Object value){check();boolean changed=values.remove(value);if(changed)revision++;return changed;}
    @Override public void clear(){check();if(!values.isEmpty()){values.clear();revision++;}}
    @Override public Iterator<E> iterator(){
        check();var iterator=values.iterator();return new Iterator<>(){
            public boolean hasNext(){check();return iterator.hasNext();}
            public E next(){check();return iterator.next();}
            public void remove(){check();iterator.remove();revision++;}
        };
    }
}
