package android.content;
public class Context {
 final Object service;
 public Context(Object service){this.service=service;}
 public <T>T getSystemService(Class<T> cls){return cls.cast(service);}
}
