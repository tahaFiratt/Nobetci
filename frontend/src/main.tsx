import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "@fontsource-variable/bricolage-grotesque/wght.css";
import "@fontsource-variable/geist-mono/wght.css";
import "./stil.css";
import { Uygulama } from "./Uygulama";

createRoot(document.getElementById("kok")!).render(<StrictMode><Uygulama /></StrictMode>);
