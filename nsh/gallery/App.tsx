import { mount } from "nsh";
import { Window } from "nsh/desktop";
import { Gallery } from "./gallery";

mount(() => (
  <Window id="main" title="FlymeX">
    <Gallery />
  </Window>
));
