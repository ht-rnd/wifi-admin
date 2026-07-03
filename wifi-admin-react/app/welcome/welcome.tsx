import htLogo from "./ht.svg";

export function Welcome() {
  return (
    <main className="flex items-center justify-center pt-16 pb-4">
      <div className="flex-1 flex flex-col items-center gap-16 min-h-0">
        <header className="flex flex-col items-center gap-9">
          <div className="w-[500px] max-w-[100vw] p-4">
            <img src={htLogo} alt="Hrvatski Telekom" className="w-full" />
          </div>
        </header>
        <div>
          <h1 style={{'fontSize': '25px'}}>WiFi parametri — zadatak</h1>
        </div>
      </div>
    </main>
  );
}

