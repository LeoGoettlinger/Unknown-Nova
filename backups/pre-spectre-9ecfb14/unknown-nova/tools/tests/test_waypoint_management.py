"""Source boundaries only; Java policies and native/world CI provide separate evidence."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
JAVA=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class WaypointManagementContracts(unittest.TestCase):
    def test_sort_is_immutable_bounded_and_dimension_aware(self):
        model=(ROOT/'core/src/main/java/dev/unknownnova/core/features/combined/WaypointBook.java').read_text()
        for token in ['enum Order { CREATED, NAME, NEAREST }','if(!p.dimension().equals(origin.dimension()))return Double.POSITIVE_INFINITY','String.CASE_INSENSITIVE_ORDER','thenComparingLong(Point::id)','if(order==Order.CREATED)return entries']:
            self.assertIn(token,model)
        ui=(JAVA/'WaypointScreen.java').read_text()
        self.assertIn('book.view(query,',ui)
        self.assertIn('Stand beim Listenaufbau',ui)
        self.assertIn('WaypointEntryScreen.edit(this,service,point)',ui)
    def test_edit_and_removal_are_owner_revision_bound_and_do_not_allocate_ids(self):
        model=(ROOT/'core/src/main/java/dev/unknownnova/core/features/combined/WaypointBook.java').read_text()
        for section,end in [('public boolean apply(Edit staged)','public static final class Removal'),('public boolean remove(Removal staged)','private void check()')]:
            code=model.split(section)[1].split(end)[0]
            for token in ['staged.owner!=this','if(!staged.current())return false','revision++']:
                self.assertIn(token,code)
            self.assertNotIn('nextId++',code)
        self.assertIn('this.points=List.copyOf(points)',model)
        self.assertIn('filter("",dimension)',model)
        self.assertIn('points.set(points.indexOf(staged.before),staged.after)',model)
    def test_existing_screens_require_explicit_destructive_review_and_world_context(self):
        transfer=(JAVA/'WaypointTransferScreen.java').read_text()
        for token in ['prepareRemoval(service.dimension())','context=service.context()','!service.accepts(context)','Löschen bestätigen','removal.points().stream()','service.book().remove(deleting)','void removed(){discard()']:
            self.assertIn(token,transfer)
        entry=(JAVA/'WaypointEntryScreen.java').read_text()
        for token in ['prepareEdit(editing.id(),point)','editRevision!=service.book().revision()','!service.accepts(editContext)','pendingEdit=null','service.book().apply(changed)','if(editing!=null)sourceValid=false']:
            self.assertIn(token,entry)
        for source in [transfer,entry]:
            for forbidden in ['Files.','sendCommand','.setPos(','.setItem(','getChunk(','.enable(','.save(']:self.assertNotIn(forbidden,source)
    def test_executable_fixtures_cover_changes_not_only_screen_tokens(self):
        core=(ROOT/'core/src/test/java/dev/unknownnova/core/ViewContracts.java').read_text()
        for token in ['waypointManagement();','count<=64','book.apply(foreignEdit)','!book.remove(stale)','Mutable removal','book.points().equals(snapshot.subList(1,count))']:
            self.assertIn(token,core)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_WAYPOINT_MANAGEMENT_SCREEN_PASS',native)
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testWaypointManagement();','UNKNOWN_NOVA_WAYPOINT_MANAGEMENT_WORLD_PASS','stale cleanup callback rejects revision ABA','cleanup resize discards pending deletion','all scoped points despite parent search hiding rows','old-world waypoint editor cannot prepare or commit']:
            self.assertIn(token,world)
        self.assertNotIn('modules().tick()',world)
