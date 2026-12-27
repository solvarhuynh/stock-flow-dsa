import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "@fontsource-variable/archivo/wdth.css";
import "@fontsource-variable/archivo/wdth-italic.css";
import "@fontsource/be-vietnam-pro/400.css";
import "@fontsource/be-vietnam-pro/500.css";
import "@fontsource/be-vietnam-pro/600.css";
import "@fontsource/be-vietnam-pro/700.css";
import "@fontsource/iosevka-charon-mono/500.css";
import "./styles.css";
import { App } from "./App";
import { Speaker } from "./deck/Notes";

const speaker = new URLSearchParams(location.search).has("speaker");
createRoot(document.getElementById("root")!).render(<StrictMode>{speaker ? <Speaker /> : <App />}</StrictMode>);
