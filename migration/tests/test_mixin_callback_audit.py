"""Structural parser fixtures only; never Java/Mixin/game runtime proof."""
import importlib.util
from pathlib import Path
import struct
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('callback_audit', ROOT/'unknown-nova/tools/audit-mixin-callbacks.py')
AUDIT = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(AUDIT)


def fixture_class(methods):
    pool = []
    def utf(text):
        data = text.encode(); pool.append(b'\x01'+struct.pack('>H',len(data))+data); return len(pool)
    def clazz(name):
        index=utf(name); pool.append(b'\x07'+struct.pack('>H',index)); return len(pool)
    own=clazz('fixture/Target'); parent=clazz('java/lang/Object')
    entries=[(utf(n),utf(d)) for n,d in methods]
    header=b'\xca\xfe\xba\xbe'+struct.pack('>HHH',0,69,len(pool)+1)+b''.join(pool)
    body=struct.pack('>HHHHHH',0x0421,own,parent,0,0,len(entries))
    body+=b''.join(struct.pack('>HHHH',0x0401,n,d,0) for n,d in entries)
    return header+body+b'\x00\x00'


class CallbackAuditTests(unittest.TestCase):
    def test_exact_class_method_descriptors_and_malformed_input(self):
        methods=[('extract','(Lfixture/State;Lfixture/Delta;)V'),('render','()V')]
        data=fixture_class(methods)
        self.assertEqual(AUDIT.class_methods(data),methods)
        for bad in [b'notaclass',data[:-4],b'\xca\xfe\xba\xbe'+b'\x00'*4+b'\x00\x02\x63']:
            with self.subTest(bad=bad[:12]),self.assertRaises(ValueError):AUDIT.class_methods(bad)
        self.assertEqual(AUDIT.descriptor_args('([I[[Lfixture/State;F)V'),['[I','[[Lfixture/State;','F'])

    def test_source_callbacks_resolve_imports_and_report_unsupported_owner(self):
        source='''package fixture.mixin;
        import fixture.Target;
        import fixture.State;
        @Mixin(Target.class) abstract class Hooks {
          @Inject(method="extract", at=@At("TAIL"))
          private void hook(State state, float tick, CallbackInfo ci) {}
          @Inject(method={"render()V"}, at=@At("HEAD"))
          private void noArgs(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {}
        }'''
        hooks,skipped=AUDIT.source_callbacks(source)
        self.assertEqual(skipped,[]); self.assertEqual(len(hooks),2)
        self.assertEqual(hooks[0]['owner'],'fixture.Target')
        self.assertEqual(hooks[0]['args'],['Lfixture/State;','F'])
        self.assertEqual(hooks[1]['args'],[])
        self.assertTrue(AUDIT.source_callbacks(source.replace('@Mixin(Target.class)','@Mixin(targets="fixture.Target")'))[1])

    def test_zip_target_mismatch_and_noarg_callback_without_claiming_runtime(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp); jar=root/'target.jar'; source=root/'src';source.mkdir()
            with zipfile.ZipFile(jar,'w') as z:
                z.writestr('fixture/Target.class',fixture_class([('extract','(Lfixture/State;Lfixture/Delta;)V'),('render','()V')]))
            path=source/'Hooks.java'
            path.write_text('''package fixture;
            @Mixin(Target.class) abstract class Hooks {
              @Inject(method="extract",at=@At("TAIL"))
              private void hook(State state,float tick,CallbackInfo ci) {}
              @Inject(method="render()V",at=@At("HEAD"))
              private void render(CallbackInfo ci) {}
            }''')
            report=AUDIT.audit(source,[str(jar)])
            self.assertEqual(report['checked_selectors'],2);self.assertEqual(len(report['issues']),1)
            self.assertEqual(report['issues'][0]['target_descriptors'],['(Lfixture/State;Lfixture/Delta;)V'])
            self.assertFalse(report['runtime_accepted']);self.assertEqual(report['unsupported'],[])
            path.write_text(path.read_text().replace('float tick','Delta delta'))
            self.assertEqual(AUDIT.audit(source,[str(jar)])['issues'],[])

    def test_nested_imported_types_use_jvm_dollar_names(self):
        self.assertEqual(AUDIT.type_descriptor('Outer.Inner',{'Outer':'fixture.Outer'},'fixture.mixin'),'Lfixture/Outer$Inner;')
        self.assertEqual(AUDIT.type_descriptor('Context',{'Context':'fixture.Provider.Context'},'fixture.mixin'),'Lfixture/Provider$Context;')
        self.assertEqual(AUDIT.type_descriptor('net.minecraft.client.DeltaTracker.Timer',{},''),'Lnet/minecraft/client/DeltaTracker$Timer;')

    def test_noninject_targets_resolve_literal_descriptors_and_missing_methods(self):
        text='''package fixture;
        @Mixin(Target.class) class Hooks {
          @WrapWithCondition(method="missing", at=@At(value="INVOKE", target="Lfixture/Other;call()V"))
          private boolean hook(Object receiver) { return true; }
          @ModifyExpressionValue(method={"render()V", "extract"}, at=@At("HEAD"))
          private boolean value(boolean original) { return original; }
        }'''
        hooks,unsupported=AUDIT.source_noninject_selectors(text)
        self.assertEqual(unsupported,[])
        self.assertEqual(hooks[0]['selectors'],['missing'])
        self.assertEqual(hooks[1]['selectors'],['render()V','extract'])
        self.assertIsNone(hooks[0]['args'])
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp);source=root/'src';source.mkdir();jar=root/'target.jar'
            (source/'Hooks.java').write_text(text)
            with zipfile.ZipFile(jar,'w') as z:
                z.writestr('fixture/Target.class',fixture_class([('render','()V'),('extract','(I)V')]))
            report=AUDIT.audit(source,[str(jar)])
            self.assertEqual(report['checked_noninject_target_selectors'],3)
            self.assertEqual(report['checked_selectors'],0)
            self.assertEqual(len(report['issues']),1)
            self.assertEqual(report['issues'][0]['selector'],'missing')
            self.assertFalse(report['runtime_accepted'])
            self.assertIn('NOT validated',report['noninject_scope'])
        self.assertTrue(AUDIT.source_noninject_selectors(text.replace('method="missing"','method=COMPUTED'))[1])
