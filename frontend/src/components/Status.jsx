export default function Status({loading,error,empty,children,retry}) {
 if(loading)return <div className="state" role="status"><span className="spinner"/> Loading…</div>;
 if(error)return <div className="state" role="alert"><strong>{[404,405,501].includes(error.status)?'Backend feature not available yet':'Unable to load data'}</strong><p>{error.message}</p>{retry&&<button onClick={retry}>Try again</button>}</div>;
 if(empty)return <div className="state"><strong>No items yet</strong><p>Connected data will appear here.</p></div>;
 return children;
}