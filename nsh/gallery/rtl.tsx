import { mount, View } from "nsh";
import { Gallery } from "./gallery";

// The gallery as it lies in a language written from the right, for the tests: nsh run rtl.tsx --target web
mount(() => (
  <View style={{ flex: 1, direction: "rtl" }}>
    <Gallery />
  </View>
));
