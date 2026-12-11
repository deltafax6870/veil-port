package foundry.veil.port;

import io.github.ocelot.glslprocessor.api.node.*;
import io.github.ocelot.glslprocessor.api.node.expression.GlslConditionalNode;
import io.github.ocelot.glslprocessor.api.visitor.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.stream.Stream;

/** Preserves grouped ternaries when serializing the pinned GLSL processor's mutable AST. */
public final class GlslPrecedence {
    private GlslPrecedence(){}
    private static final Field OUTPUT;
    static{try{OUTPUT=GlslNodeStringWriter.class.getDeclaredField("builder");OUTPUT.setAccessible(true);}catch(ReflectiveOperationException error){throw new ExceptionInInitializerError(error);}}
    private static final ClassValue<List<Field>> CHILDREN=new ClassValue<>(){
        @Override protected List<Field> computeValue(Class<?> type){
            var result=new ArrayList<Field>();for(var field:type.getDeclaredFields())if(!Modifier.isStatic(field.getModifiers()) &&
                (GlslNode.class.isAssignableFrom(field.getType()) || List.class.isAssignableFrom(field.getType()))){field.setAccessible(true);result.add(field);}return List.copyOf(result);
        }
    };
    public static String source(GlslTree tree){
        var normalized=new IdentityHashMap<GlslNode,GlslNode>();rewrite(tree.getBody(),normalized);return tree.toSourceString();
    }
    private static GlslNode rewrite(GlslNode node,IdentityHashMap<GlslNode,GlslNode> normalized){
        var previous=normalized.get(node);if(previous!=null)return previous;
        if(node instanceof Grouped)return node;
        GlslNode output=node instanceof GlslConditionalNode?new Grouped(node):node;normalized.put(node,output);
        try{
            for(var field:CHILDREN.get(node.getClass())){
                var child=field.get(node);
                if(child instanceof GlslNode value)field.set(node,rewrite(value,normalized));
                else if(child instanceof List<?> list)rewrite(list,normalized);
            }
        }catch(ReflectiveOperationException failure){throw new IllegalStateException("Cannot preserve GLSL expression precedence",failure);}
        return output;
    }
    @SuppressWarnings({"rawtypes","unchecked"}) private static void rewrite(List list,IdentityHashMap<GlslNode,GlslNode> normalized){
        for(int i=0;i<list.size();i++)if(list.get(i) instanceof GlslNode child){var next=rewrite(child,normalized);if(next!=child)list.set(i,next);}
    }
    private record Grouped(GlslNode original) implements GlslNode {
        @Override public void visit(GlslNodeVisitor visitor){
            if(visitor instanceof GlslNodeStringWriter writer){
                try{
                    var output=(StringBuilder)OUTPUT.get(writer);output.append('(');original.visit(writer.inline());writer.trimSemicolon();output.append(')');
                }catch(IllegalAccessException failure){throw new IllegalStateException("Cannot group GLSL conditional output",failure);}
            }else original.visit(visitor);
        }
        @Override public GlslNodeType getNodeType(){return original.getNodeType();}
        @Override public Stream<GlslNode> stream(){return Stream.of(original);}
    }
}
